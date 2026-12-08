package com.example.moneynottam.utils;

import android.content.Context;
import com.example.moneynottam.data.local.AppDatabase;
import com.example.moneynottam.data.local.AutoPayDao;
import com.example.moneynottam.data.local.TransactionDao;
import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.data.model.CategorySpending;
import com.example.moneynottam.data.model.Transaction;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FinanceBotEngine {

    public interface BotCallback {
        void onResponse(String answer);
    }

    private static class Topic {
        String id;
        List<String> keywords = new ArrayList<>();
        String title;
        String response;
        String responseTanglish;
    }

    private static List<Topic> cachedTopics = null;

    private static synchronized List<Topic> loadKnowledgeBase(Context context) {
        if (cachedTopics != null) return cachedTopics;

        List<Topic> topics = new ArrayList<>();
        try {
            InputStream is = context.getAssets().open("nottam_knowledge_base.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();

            String jsonString = new String(buffer, StandardCharsets.UTF_8);
            JSONObject jsonObject = new JSONObject(jsonString);
            JSONArray topicsArray = jsonObject.getJSONArray("topics");

            for (int i = 0; i < topicsArray.length(); i++) {
                JSONObject tObj = topicsArray.getJSONObject(i);
                Topic t = new Topic();
                t.id = tObj.optString("id");
                t.title = tObj.optString("title");
                t.response = tObj.optString("response");
                t.responseTanglish = tObj.optString("response_tanglish", t.response);

                JSONArray kwArray = tObj.optJSONArray("keywords");
                if (kwArray != null) {
                    for (int k = 0; k < kwArray.length(); k++) {
                        t.keywords.add(kwArray.getString(k).toLowerCase(Locale.ROOT));
                    }
                }
                topics.add(t);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        cachedTopics = topics;
        return topics;
    }

    public static void generateResponse(Context context, String userQuery, BotCallback callback) {
        if (userQuery == null || userQuery.trim().isEmpty()) {
            callback.onResponse("Hello! 👋 I'm **Nootam AI**, your personal finance assistant. Ask me anything in Tanglish or English!");
            return;
        }

        String rawQuery = userQuery.toLowerCase(Locale.ROOT).trim();
        boolean isTanglish = isTanglishQuery(rawQuery);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getDatabase(context);
            TransactionDao txDao = db.transactionDao();
            AutoPayDao apDao = db.autoPayDao();
            UserSessionManager session = new UserSessionManager(context);
            String userName = session.getUserName();
            List<Topic> topics = loadKnowledgeBase(context);

            String reply;

            // 1. Live Balance & Financial Health Check
            if (isLiveBalanceQuery(rawQuery)) {
                reply = handleLiveBalance(txDao, userName, isTanglish);
            }
            // 2. Gold / Silver / AutoPay Status
            else if (isAutoPayGoldQuery(rawQuery)) {
                reply = handleAutoPayGoldStatus(txDao, apDao, isTanglish);
            }
            // 3. Friend Loans / Kadan (Lent Money)
            else if (isLentKadanQuery(rawQuery)) {
                reply = handleLentKadanStatus(txDao, isTanglish);
            }
            // 4. Highest Expense Category & Breakdown
            else if (isTopSpendingQuery(rawQuery)) {
                reply = handleTopSpendingCategory(txDao, isTanglish);
            }
            // 5. Savings Advice & Tips
            else if (isSavingsAdviceQuery(rawQuery)) {
                reply = handleSavingsAdvice(txDao, isTanglish);
            }
            // 6. Greetings & Chit-chat
            else if (isGreetingQuery(rawQuery)) {
                reply = handleGreetings(userName, isTanglish);
            }
            // 7. Thank you / Compliment
            else if (isThankYouQuery(rawQuery)) {
                reply = isTanglish 
                        ? "Romba nandri " + userName + "! 😊 Unga savings & budget pathi eppovum guide panna naa ready-ah irukken. Vera edhavadhu doubt irukka?"
                        : "You're most welcome, " + userName + "! 😊 I'm always here to help you grow your wealth and stay on budget. Anything else you'd like to check?";
            }
            // 8. Knowledge Base matching with dual Tanglish/English support
            else {
                Topic bestTopic = findBestMatch(rawQuery, topics);
                if (bestTopic != null) {
                    reply = isTanglish ? bestTopic.responseTanglish : bestTopic.response;
                } else {
                    reply = isTanglish
                            ? "Naa ungaloda personal finance buddy **Nootam AI** 🤖\n\n" +
                              "Neenga ketta question-ku exact info kidaikala. Aana enkitta neenga ithula kettu paarkkalam:\n\n" +
                              "• 💳 *'En kaila evlo balance irukku?'*\n" +
                              "• 🪙 *'Gold AutoPay status enna?'*\n" +
                              "• 🤝 *'Friends ku evlo kadan kuduthen?'*\n" +
                              "• 💡 *'50/30/20 budget rule sollu'*\n" +
                              "• 💰 *'Kaasu epdi save panradhu?'*\n" +
                              "• 📈 *'SIP na enna?'*"
                            : "I'm **Nootam AI**, your personal finance coach 🤖\n\n" +
                              "I didn't find an exact match for your question, but you can ask me:\n\n" +
                              "• 💳 *'What is my live available balance?'*\n" +
                              "• 🪙 *'What is my Gold & AutoPay investment status?'*\n" +
                              "• 🤝 *'Show my pending lent loans to friends'*\n" +
                              "• 💡 *'Explain 50/30/20 budgeting rule'*\n" +
                              "• 💰 *'Give me smart tips to save money'*\n" +
                              "• 📈 *'How does Mutual Fund SIP work?'*";
                }
            }

            final String finalReply = reply;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onResponse(finalReply));
        });
    }

    private static String handleLiveBalance(TransactionDao dao, String userName, boolean isTanglish) {
        long startMonth = DateUtils.getStartOfMonth();
        long endMonth = DateUtils.getEndOfMonth();
        double inc = dao.getIncomeBetweenDatesSync(startMonth, endMonth);
        double exp = dao.getExpenseBetweenDatesSync(startMonth, endMonth);
        double sav = dao.getSavingsBetweenDatesSync(startMonth, endMonth);
        double lent = dao.getPendingLentBetweenDatesSync(startMonth, endMonth);
        double opening = dao.getOpeningBalanceBeforeDateSync(startMonth);
        double availableBalance = opening + inc - exp - sav - lent;

        if (isTanglish) {
            String advice = availableBalance > 10000 
                    ? "🌟 Super " + userName + "! Unga balance healthy-ah irukku. Idhula oru chinna part Gold/SIP-la invest pannalam!"
                    : availableBalance > 2000
                    ? "👍 Good balance! Essential selavugala concentrate pannunga."
                    : "⚠️ Balance kuraiva irukku. Month end varaikum extra shopping & outside food control pannunga!";

            return "📊 **" + userName + ", Ungaloda Live Financial Status (" + DateUtils.getCurrentMonthName() + ")**:\n\n" +
                    "• 💳 **Kaila Iruka Available Balance**: **" + CurrencyUtils.formatRupee(availableBalance) + "**\n" +
                    "• 🟢 **Indha Month Income**: +" + CurrencyUtils.formatRupee(inc) + "\n" +
                    "• 🔵 **Saved & Invested (Wealth)**: " + CurrencyUtils.formatRupee(sav) + " 🪙\n" +
                    "• 🔴 **Total Selavu (Spent)**: -" + CurrencyUtils.formatRupee(exp) + "\n" +
                    (lent > 0 ? "• 🤝 **Friends-ku Kudutha Kadan (Pending)**: -" + CurrencyUtils.formatRupee(lent) + " *(Thirumba vandha balance-la add aagidum)*\n" : "") +
                    "\n💡 **Personal Insight**: " + advice;
        } else {
            return "📊 **Live Financial Summary for " + userName + " (" + DateUtils.getCurrentMonthName() + ")**:\n\n" +
                    "• 💳 **Available to Spend**: **" + CurrencyUtils.formatRupee(availableBalance) + "**\n" +
                    "• 🟢 **Monthly Income**: +" + CurrencyUtils.formatRupee(inc) + "\n" +
                    "• 🔵 **Wealth Created (Saved/Invested)**: " + CurrencyUtils.formatRupee(sav) + "\n" +
                    "• 🔴 **Total Expenses**: -" + CurrencyUtils.formatRupee(exp) + "\n" +
                    (lent > 0 ? "• 🤝 **Pending Loans to Friends**: -" + CurrencyUtils.formatRupee(lent) + "\n" : "") +
                    "\n💡 **Tip**: " + (inc > 0 ? "You have invested " + String.format(Locale.getDefault(), "%.1f%%", (sav / inc) * 100.0) + " of your income into wealth assets this month! 🚀" : "Log your salary to track your exact savings rate.");
        }
    }

    private static String handleAutoPayGoldStatus(TransactionDao dao, AutoPayDao apDao, boolean isTanglish) {
        List<AutoPayRule> rules = apDao.getActiveRulesSync();
        int activeCount = rules != null ? rules.size() : 0;
        double dailyCommitted = apDao.getTotalDailyAutoPayAmountSync();

        long start = DateUtils.getStartOfMonth();
        long end = DateUtils.getEndOfMonth();
        double monthlySavings = dao.getSavingsBetweenDatesSync(start, end);

        if (isTanglish) {
            return "⚡ **Ungaloda AutoPay & Gold/Silver Status**:\n\n" +
                    "• 🪙 **Active AutoPay Rules**: " + activeCount + " rules running\n" +
                    "• 💰 **Daily Auto-Investment**: " + CurrencyUtils.formatRupee(dailyCommitted) + " / day\n" +
                    "• 📈 **Indha Month Total Wealth Saved**: " + CurrencyUtils.formatRupee(monthlySavings) + "\n\n" +
                    "💡 **Nootam AI Tip**: Daily ₹50 digital gold invest pandrathu 1 year-la ₹18,000+ pure gold assets create pannum! Home dashboard-la **'⚡ AutoPay'** card click panni new rules add pannikkalam.";
        } else {
            return "⚡ **Your AutoPay & Gold/Silver Automation Status**:\n\n" +
                    "• 🪙 **Active AutoPay Rules**: " + activeCount + " active\n" +
                    "• 💰 **Daily Auto-Deduction**: " + CurrencyUtils.formatRupee(dailyCommitted) + " / day\n" +
                    "• 📈 **Total Wealth Accumulated This Month**: " + CurrencyUtils.formatRupee(monthlySavings) + "\n\n" +
                    "💡 **Tip**: Automated micro-investments build effortless discipline. Tap the AutoPay card on the Home screen to manage your rules.";
        }
    }

    private static String handleLentKadanStatus(TransactionDao dao, boolean isTanglish) {
        long start = DateUtils.getStartOfMonth();
        long end = DateUtils.getEndOfMonth();
        double pendingLent = dao.getPendingLentBetweenDatesSync(start, end);
        List<Transaction> lentList = dao.getLentTransactionsSync();

        double pendingBorrowed = dao.getTotalPendingBorrowedSync();
        List<Transaction> borrowedList = dao.getBorrowedTransactionsSync();

        StringBuilder borrowers = new StringBuilder();
        if (lentList != null) {
            for (Transaction t : lentList) {
                if (Transaction.STATUS_PENDING.equals(t.getLoanStatus())) {
                    if (borrowers.length() > 0) borrowers.append(", ");
                    String name = t.getBorrowerName() != null && !t.getBorrowerName().isEmpty() ? t.getBorrowerName() : t.getTitle();
                    borrowers.append(name).append(" (").append(CurrencyUtils.formatRupee(t.getAmount())).append(")");
                }
            }
        }

        StringBuilder heldFromFriends = new StringBuilder();
        if (borrowedList != null) {
            for (Transaction t : borrowedList) {
                if (Transaction.STATUS_PENDING.equals(t.getLoanStatus())) {
                    if (heldFromFriends.length() > 0) heldFromFriends.append(", ");
                    String name = t.getBorrowerName() != null && !t.getBorrowerName().isEmpty() ? t.getBorrowerName() : t.getTitle();
                    heldFromFriends.append(name).append(" (").append(CurrencyUtils.formatRupee(t.getAmount())).append(")");
                }
            }
        }

        if (isTanglish) {
            if (pendingLent > 0 || pendingBorrowed > 0) {
                StringBuilder sb = new StringBuilder("🤝 **Friends Kadan & Hold Summary**:\n\n");
                if (pendingLent > 0) {
                    sb.append("• ⏳ **Friends-ku Kudutha Kadan (Pending)**: **").append(CurrencyUtils.formatRupee(pendingLent)).append("**\n");
                    if (borrowers.length() > 0) sb.append("• 👤 **Pending From**: ").append(borrowers).append("\n");
                }
                if (pendingBorrowed > 0) {
                    sb.append("• 💼 **Friends Vachiko-nu Thandha Kaasu (To Return)**: **").append(CurrencyUtils.formatRupee(pendingBorrowed)).append("**\n");
                    if (heldFromFriends.length() > 0) sb.append("• 👤 **Return To**: ").append(heldFromFriends).append("\n");
                }
                sb.append("\n💡 **Tip**: Money settle aanadhum card-la irukura button tap panni **Returned ✓** mark pannunga!");
                return sb.toString();
            } else {
                return "🤝 **Friend Loans & Hold Status**: Ungalukku ippo yar kitteyum pending kadan or thiruppi thara vendiya kaasu illa! 👍 Ella settle aagiyachu.";
            }
        } else {
            if (pendingLent > 0 || pendingBorrowed > 0) {
                StringBuilder sb = new StringBuilder("🤝 **Friends Loan & Held Money Summary**:\n\n");
                if (pendingLent > 0) {
                    sb.append("• ⏳ **Pending to Receive (Lent)**: **").append(CurrencyUtils.formatRupee(pendingLent)).append("**\n");
                    if (borrowers.length() > 0) sb.append("• 👤 **Borrowers**: ").append(borrowers).append("\n");
                }
                if (pendingBorrowed > 0) {
                    sb.append("• 💼 **Holding for Friends (To Return)**: **").append(CurrencyUtils.formatRupee(pendingBorrowed)).append("**\n");
                    if (heldFromFriends.length() > 0) sb.append("• 👤 **Return To**: ").append(heldFromFriends).append("\n");
                }
                sb.append("\n💡 **Tip**: Tap the status pill on any transaction card once settled.");
                return sb.toString();
            } else {
                return "🤝 **Friend Loans & Hold Status**: You have no pending lent loans or friend-held money! Everything is settled. 👍";
            }
        }
    }

    private static String handleTopSpendingCategory(TransactionDao dao, boolean isTanglish) {
        long start = DateUtils.getStartOfMonth();
        long end = DateUtils.getEndOfMonth();
        double totalExp = dao.getExpenseBetweenDatesSync(start, end);

        if (totalExp <= 0) {
            return isTanglish 
                    ? "📊 Indha month neenga innum perusa selavu pannala! Super control 👍" 
                    : "📊 You haven't logged any major expenses this month yet! Great control 👍";
        }

        return isTanglish
                ? "📊 **Indha Month Spending Summary**:\n\n" +
                  "• 🔴 **Total Selavu**: " + CurrencyUtils.formatRupee(totalExp) + "\n" +
                  "• **Analytics Tab** open panni paatha, ungaloda Food, Shopping, Bills category-wise Donut Chart percentage-oda neat-ah kaatum!\n\n" +
                  "💡 **Tip**: Food & Outside dining 15%-kulla irukka mari paathukonga."
                : "📊 **This Month Expense Overview**:\n\n" +
                  "• 🔴 **Total Spent**: " + CurrencyUtils.formatRupee(totalExp) + "\n" +
                  "• Check the **Analytics Tab** for the full category percentage donut chart (Food, Transport, Bills, Shopping).\n\n" +
                  "💡 **Tip**: Keep Food & Lifestyle spending under 15–20% of your total income.";
    }

    private static String handleSavingsAdvice(TransactionDao dao, boolean isTanglish) {
        if (isTanglish) {
            return "💰 **Kaasu Save panna Nootam AI-oda 5 Super Tips**:\n\n" +
                    "1. **50/30/20 Rule**: 50% Needs, 30% Wants, 20% Compulsory Savings!\n" +
                    "2. **Pay Yourself First**: Salary vandha first morning-ve 20% savings/SIP-ku anupirunga.\n" +
                    "3. **Micro-expenses Track**: Dhinamum ₹20 tea + ₹60 snacks month-ku ₹2,400 aagum. MoneyNootam-la note pannunga.\n" +
                    "4. **24 Hours Rule**: ₹1,000 mela iruka unnecessary shopping-ku 24 hours wait panni yosinga.\n" +
                    "5. **Daily Gold AutoPay**: Daily ₹20 or ₹50 gold/silver la auto-invest panni periya wealth create pannunga 🪙";
        } else {
            return "💰 **5 Core Wealth Habits to Maximize Your Savings**:\n\n" +
                    "1. **The 50/30/20 Rule**: Allocate 50% to Needs, 30% to Lifestyle, and 20% to Wealth Investments.\n" +
                    "2. **Pay Yourself First**: Invest 20% the moment your salary credits, before spending on anything else.\n" +
                    "3. **Track Micro-Spends**: Daily small purchases add up to thousands per month. Log everything diligently.\n" +
                    "4. **The 24-Hour Rule**: Wait 24 hours before making any impulse purchase above ₹1,000.\n" +
                    "5. **Automate Micro-Savings**: Use MoneyNootam's Daily AutoPay to accumulate Gold & SIPs steadily.";
        }
    }

    private static String handleGreetings(String userName, boolean isTanglish) {
        if (isTanglish) {
            return "Vanakkam " + userName + "! 👋 Romba nalla irukeengala? Naa unga personal finance buddy **Nootam AI** 🤖\n\n" +
                    "Enkitta neenga yenna venalum kekkalam:\n" +
                    "• *'En kaila evlo balance irukku?'*\n" +
                    "• *'Gold AutoPay status enna?'*\n" +
                    "• *'Friends ku kudutha kadan evlo pending?'*\n" +
                    "• *'Kaasu epdi save panradhu?'*\n" +
                    "• *'50/30/20 budget rule sollu'*\n\n" +
                    "Solunga, innaiku ungalukku yenna help venum? 😊";
        } else {
            return "Hello " + userName + "! 👋 I'm **Nootam AI**, your personal finance coach and assistant.\n\n" +
                    "Here are some things you can ask me:\n" +
                    "• *'What is my live available balance?'*\n" +
                    "• *'What is my Gold & AutoPay status?'*\n" +
                    "• *'Show pending loans to friends'*\n" +
                    "• *'How can I save more money?'*\n" +
                    "• *'Explain the 50/30/20 rule'*\n\n" +
                    "How can I assist you today? 😊";
        }
    }

    private static boolean isTanglishQuery(String q) {
        String[] tanglishKeywords = {
                "yen", "enoda", "kaila", "evlo", "evalo", "irukku", "iruku", "panrathu", "pandrathu",
                "panren", "panniruken", "pannalam", "kaasu", "panam", "selavu", "sambalam", "sampalam",
                "thangam", "velli", "kadan", "kuduthen", "kuduthu", "vangunen", "kudukalam", "podanum",
                "nalla", "solu", "sollu", "solunga", "theriyanum", "pathi", "matham", "vanakkam",
                "macha", "bro", "bhai", "nandri", "paaru", "parunga", "eppadi", "epdi", "enna",
                "ethula", "athigam", "kuraika", "podurathu", "thirumba", "enga", "kuduka", "vaanga", "da"
        };
        for (String kw : tanglishKeywords) {
            if (q.contains(kw)) return true;
        }
        return false;
    }

    private static boolean isLiveBalanceQuery(String q) {
        return q.contains("balance") || q.contains("how much money") || q.contains("kaila evlo") ||
                q.contains("yen balance") || q.contains("enoda balance") || q.contains("available money") ||
                q.contains("financial status") || q.contains("my stats") || q.contains("evalo irukku") ||
                q.contains("panam evlo");
    }

    private static boolean isAutoPayGoldQuery(String q) {
        return (q.contains("autopay") || q.contains("auto pay") || q.contains("gold") || q.contains("silver") ||
                q.contains("thangam") || q.contains("velli")) && 
                (q.contains("status") || q.contains("evlo") || q.contains("how much") || q.contains("invest") || q.contains("daily"));
    }

    private static boolean isLentKadanQuery(String q) {
        return q.contains("kadan") || q.contains("lent") || q.contains("loan") || q.contains("borrow") ||
                q.contains("kuduthen") || q.contains("kudutha") || q.contains("friend") ||
                q.contains("vachiko") || q.contains("hold") || q.contains("vangikuren");
    }

    private static boolean isTopSpendingQuery(String q) {
        return q.contains("athigam") || q.contains("top expense") || q.contains("ethula") ||
                q.contains("most spent") || q.contains("highest expense") || q.contains("breakdown");
    }

    private static boolean isSavingsAdviceQuery(String q) {
        return (q.contains("save") || q.contains("semippu") || q.contains("saving")) &&
                (q.contains("tip") || q.contains("epdi") || q.contains("how") || q.contains("increase") || q.contains("advice") || q.contains("kuraika"));
    }

    private static boolean isGreetingQuery(String q) {
        return q.equals("hi") || q.equals("hello") || q.equals("hey") || q.equals("vanakkam") ||
                q.equals("hai") || q.equals("macha") || q.equals("bro") || q.equals("bhai") ||
                q.equals("who are you") || q.equals("help") || q.equals("yaar nee");
    }

    private static boolean isThankYouQuery(String q) {
        return q.contains("thank") || q.contains("nandri") || q.contains("super") || q.contains("good") ||
                q.contains("thanks") || q.contains("romba nalla") || q.contains("thx");
    }

    private static Topic findBestMatch(String query, List<Topic> topics) {
        String normalizedQuery = normalizeTanglish(query);
        String[] queryWords = normalizedQuery.split("\\s+");
        Topic bestMatch = null;
        int highestScore = 0;

        for (Topic topic : topics) {
            int score = 0;

            for (String kw : topic.keywords) {
                String normalizedKw = normalizeTanglish(kw);
                if (normalizedQuery.contains(normalizedKw)) {
                    score += 15;
                } else if (normalizedKw.contains(normalizedQuery) && normalizedQuery.length() > 4) {
                    score += 10;
                } else {
                    for (String w : queryWords) {
                        if (w.length() > 2) {
                            if (normalizedKw.equals(w)) {
                                score += 5;
                            } else if (normalizedKw.contains(w) || w.contains(normalizedKw)) {
                                score += 2;
                            }
                        }
                    }
                }
            }

            if (score > highestScore && score >= 4) {
                highestScore = score;
                bestMatch = topic;
            }
        }

        return bestMatch;
    }

    private static String normalizeTanglish(String input) {
        if (input == null) return "";
        String s = input.toLowerCase(Locale.ROOT);
        s = s.replace("epdi", "how").replace("yeppadi", "how")
             .replace("panrathu", "").replace("pandrathu", "")
             .replace("kaasu", "money").replace("panam", "money")
             .replace("selavu", "expense").replace("sampalam", "salary").replace("sambalam", "salary")
             .replace("thangam", "gold").replace("velli", "silver")
             .replace("kadan", "loan debt").replace("matham", "month");
        return s;
    }
}