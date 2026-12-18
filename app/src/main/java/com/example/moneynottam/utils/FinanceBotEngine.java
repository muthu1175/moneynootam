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
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static class FinancialSnapshot {
        String userName;
        double income;
        double expense;
        double savings;
        double pendingLent;
        double pendingBorrowed;
        double openingBalance;
        double availableBalance;

        double prevIncome;
        double prevExpense;
        double prevSavings;

        int dayOfMonth;
        int totalDaysInMonth;
        int daysLeft;
        double dailyBurnRate;
        double safeDailyBudget;
        double savingsRate;

        List<CategorySpending> topCategories = new ArrayList<>();
        List<Transaction> sortedExpenses = new ArrayList<>();
        List<AutoPayRule> activeAutoPayRules = new ArrayList<>();
        double dailyAutoPayCommitted;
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
            callback.onResponse("Hello! 👋 I'm **Nootam AI**, your personal finance brain. Ask me anything in Tanglish or English!");
            return;
        }

        String rawQuery = normalizeVoiceAndTamilInput(userQuery.toLowerCase(Locale.ROOT).trim());
        boolean isTanglish = isTanglishQuery(rawQuery) || containsTamilUnicode(userQuery);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getDatabase(context);
            TransactionDao txDao = db.transactionDao();
            AutoPayDao apDao = db.autoPayDao();
            UserSessionManager session = new UserSessionManager(context);
            String userName = session.getUserName();
            List<Topic> topics = loadKnowledgeBase(context);

            FinancialSnapshot snap = buildSnapshot(txDao, apDao, userName);
            String reply;

            // 1. Purchase / Affordability Reasoning ("Can I buy 3000 phone?", "2000 spend pannalama?")
            if (isAffordabilityQuery(rawQuery)) {
                reply = handleAffordabilityReasoning(rawQuery, snap, isTanglish);
            }
            // 2. Compounding / SIP / Gold Future Value Calculator ("1000 monthly sip 5 years")
            else if (isInvestmentProjectionQuery(rawQuery)) {
                reply = handleInvestmentProjection(rawQuery, snap, isTanglish);
            }
            // 3. Salary / Budget Split Planner ("salary 30000 epdi split panradhu?")
            else if (isBudgetSplitQuery(rawQuery)) {
                reply = handleBudgetSplitReasoning(rawQuery, snap, isTanglish);
            }
            // 4. Natural-Language Transaction Logging ("expenses la 200 for food in blinkit", "income 15000 salary")
            else if (isTransactionLogIntent(rawQuery)) {
                reply = handleChatTransactionLog(context, txDao, userQuery, rawQuery, snap, isTanglish);
            }
            // 5. Category-Specific Deep Dive ("food la evlo selavu?", "shopping expenses")
            else if (detectQueriedCategory(rawQuery) != null && !isSavingsAdviceQuery(rawQuery)) {
                reply = handleCategoryDeepDive(detectQueriedCategory(rawQuery), snap, isTanglish);
            }
            // 5. Full Financial Health Diagnosis / Month Comparison / Daily Budget
            else if (isFinancialAnalysisQuery(rawQuery) || isMonthComparisonQuery(rawQuery)) {
                reply = handleDeepFinancialAnalysis(snap, isTanglish);
            }
            // 6. Live Balance & Financial Health Check
            else if (isLiveBalanceQuery(rawQuery)) {
                reply = handleLiveBalance(txDao, userName, snap, isTanglish);
            }
            // 7. Gold / Silver / AutoPay Status
            else if (isAutoPayGoldQuery(rawQuery)) {
                reply = handleAutoPayGoldStatus(txDao, apDao, snap, isTanglish);
            }
            // 8. Friend Loans / Kadan & Friend Hold
            else if (isLentKadanQuery(rawQuery)) {
                reply = handleLentKadanStatus(txDao, isTanglish);
            }
            // 9. Highest Expense Category & Breakdown
            else if (isTopSpendingQuery(rawQuery)) {
                reply = handleTopSpendingCategory(txDao, snap, isTanglish);
            }
            // 10. Personalized Savings Advice
            else if (isSavingsAdviceQuery(rawQuery)) {
                reply = handleSavingsAdvice(txDao, snap, isTanglish);
            }
            // 11. Greetings & Chit-chat
            else if (isGreetingQuery(rawQuery)) {
                reply = handleGreetings(userName, snap, isTanglish);
            }
            // 12. Thank you / Compliment
            else if (isThankYouQuery(rawQuery)) {
                reply = isTanglish
                        ? "Romba nandri " + userName + "! 😊 Unga savings & budget pathi eppovum think panni guide panna naa ready-ah irukken. Vera edhavadhu doubt irukka?"
                        : "You're most welcome, " + userName + "! 😊 I'm always here to analyze your finances and help you grow wealth. What would you like to check next?";
            }
            // 13. Knowledge Base matching with dual Tanglish/English support + Smart Contextual Fallback
            else {
                Topic bestTopic = findBestMatch(rawQuery, topics);
                if (bestTopic != null) {
                    reply = isTanglish ? bestTopic.responseTanglish : bestTopic.response;
                } else {
                    reply = handleSmartContextualFallback(rawQuery, snap, isTanglish);
                }
            }

            final String finalReply = reply;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onResponse(finalReply));
        });
    }

    private static FinancialSnapshot buildSnapshot(TransactionDao txDao, AutoPayDao apDao, String userName) {
        FinancialSnapshot s = new FinancialSnapshot();
        s.userName = userName;

        long startMonth = DateUtils.getStartOfMonth();
        long endMonth = DateUtils.getEndOfMonth();
        long prevStart = DateUtils.getStartOfPreviousMonth();
        long prevEnd = DateUtils.getEndOfPreviousMonth();

        s.income = txDao.getIncomeBetweenDatesSync(startMonth, endMonth);
        s.expense = txDao.getExpenseBetweenDatesSync(startMonth, endMonth);
        s.savings = txDao.getSavingsBetweenDatesSync(startMonth, endMonth);
        s.pendingLent = txDao.getPendingLentBetweenDatesSync(startMonth, endMonth);
        s.pendingBorrowed = txDao.getTotalPendingBorrowedSync();
        s.openingBalance = txDao.getOpeningBalanceBeforeDateSync(startMonth);
        s.availableBalance = s.openingBalance + s.income - s.expense - s.savings - s.pendingLent;

        s.prevIncome = txDao.getIncomeBetweenDatesSync(prevStart, prevEnd);
        s.prevExpense = txDao.getExpenseBetweenDatesSync(prevStart, prevEnd);
        s.prevSavings = txDao.getSavingsBetweenDatesSync(prevStart, prevEnd);

        Calendar cal = Calendar.getInstance();
        s.dayOfMonth = Math.max(1, cal.get(Calendar.DAY_OF_MONTH));
        s.totalDaysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        s.daysLeft = Math.max(1, s.totalDaysInMonth - s.dayOfMonth + 1);

        s.dailyBurnRate = s.expense / s.dayOfMonth;
        s.safeDailyBudget = s.availableBalance > 0 ? (s.availableBalance / s.daysLeft) : 0.0;
        s.savingsRate = s.income > 0 ? (s.savings / s.income) * 100.0 : 0.0;

        List<CategorySpending> cats = txDao.getCategoryWiseExpensesBetweenDatesSync(startMonth, endMonth);
        if (cats != null) s.topCategories = cats;

        List<Transaction> exps = txDao.getExpenseTransactionsSortedByAmountSync(startMonth, endMonth);
        if (exps != null) s.sortedExpenses = exps;

        List<AutoPayRule> rules = apDao.getActiveRulesSync();
        if (rules != null) s.activeAutoPayRules = rules;
        s.dailyAutoPayCommitted = apDao.getTotalDailyAutoPayAmountSync();

        return s;
    }

    // ==================== AUTONOMOUS THINKING & REASONING HANDLERS ====================

    private static String handleAffordabilityReasoning(String rawQuery, FinancialSnapshot s, boolean isTanglish) {
        List<Double> numbers = extractNumbers(rawQuery);
        double purchaseCost = numbers.isEmpty() ? 0.0 : numbers.get(0);

        if (purchaseCost <= 0) {
            return isTanglish
                    ? "🤔 Neenga evlo amount spend panna yosikireenga nu sollunga (e.g., *'2500 ku shoe vaangalama?'*). Unga current balance (" + CurrencyUtils.formatRupee(s.availableBalance) + ") & month-end days vachu calculate panni solren!"
                    : "🤔 Tell me the exact amount you're thinking of spending (e.g., *'Can I buy a ₹2,500 headphone?'*). I'll evaluate it against your live balance (" + CurrencyUtils.formatRupee(s.availableBalance) + ") and remaining days this month!";
        }

        double afterBalance = s.availableBalance - purchaseCost;
        double safeDailyBefore = s.safeDailyBudget;
        double safeDailyAfter = afterBalance > 0 ? (afterBalance / s.daysLeft) : 0.0;

        String verdictEn;
        String verdictTa;
        if (s.availableBalance <= 0) {
            verdictEn = "🔴 **Recommendation: Hold Off.** Your spendable balance is already depleted for this month.";
            verdictTa = "🔴 **My Advice: Ippo Vaangadheenga.** Unga kaila iruka own balance already zero/negative-la irukku.";
        } else if (afterBalance < 0) {
            verdictEn = "🔴 **Recommendation: Not Affordable Right Now.** You are short by **" + CurrencyUtils.formatRupee(Math.abs(afterBalance)) + "**."
                    + (s.pendingBorrowed > 0 ? " *(Don't use the " + CurrencyUtils.formatRupee(s.pendingBorrowed) + " you're holding for friends!)*" : "");
            verdictTa = "🔴 **My Advice: Ippo Vaanga Mudiyaadhu.** Indha purchase-ku unga kitta innum **" + CurrencyUtils.formatRupee(Math.abs(afterBalance)) + "** kammiya irukku."
                    + (s.pendingBorrowed > 0 ? " *(Friends vachiko nu kudutha " + CurrencyUtils.formatRupee(s.pendingBorrowed) + "-ah use pannidadheenga!)*" : "");
        } else if (safeDailyAfter < 100 && s.daysLeft > 3) {
            verdictEn = "🟡 **Recommendation: Be Careful (Tight Budget).** After spending " + CurrencyUtils.formatRupee(purchaseCost)
                    + ", you'll only have **" + CurrencyUtils.formatRupee(safeDailyAfter) + "/day** left for the remaining " + s.daysLeft + " days. Try applying the **24-hour rule** first!";
            verdictTa = "🟡 **My Advice: Konjam Yosinga (Tight Budget).** " + CurrencyUtils.formatRupee(purchaseCost)
                    + " selavu panna, meedhi iruka " + s.daysLeft + " naaluku oru naaluku verum **" + CurrencyUtils.formatRupee(safeDailyAfter) + "** thaan irukum. 24 hours wait panni thevai-na mattum vaangunga!";
        } else {
            verdictEn = "🟢 **Recommendation: Yes, You Can Afford It!** Even after buying this, you'll still have **"
                    + CurrencyUtils.formatRupee(afterBalance) + "** (**" + CurrencyUtils.formatRupee(safeDailyAfter) + "/day**) for the next " + s.daysLeft + " days.";
            verdictTa = "🟢 **My Advice: தாராளமா Vaangalam (Safe)!** Idha vaangina apramum unga kitta **"
                    + CurrencyUtils.formatRupee(afterBalance) + "** (daily **" + CurrencyUtils.formatRupee(safeDailyAfter) + "**) remaining " + s.daysLeft + " days-ku irukum!";
        }

        if (isTanglish) {
            return "🧠 **Nootam AI Purchase Decision (" + CurrencyUtils.formatRupee(purchaseCost) + ")**:\n\n" +
                    "• 💳 **Current Available Balance**: " + CurrencyUtils.formatRupee(s.availableBalance) + "\n" +
                    "• 📅 **Month-end varaikum meedhi naal**: " + s.daysLeft + " days\n" +
                    "• 📉 **Spend panna apram balance**: " + CurrencyUtils.formatRupee(afterBalance) + "\n" +
                    "• ⚖️ **Daily Safe Budget Change**: " + CurrencyUtils.formatRupee(safeDailyBefore) + "/day ➔ **" + CurrencyUtils.formatRupee(safeDailyAfter) + "/day**\n\n" +
                    verdictTa;
        } else {
            return "🧠 **Nootam AI Purchase Evaluation (" + CurrencyUtils.formatRupee(purchaseCost) + ")**:\n\n" +
                    "• 💳 **Current Spendable Balance**: " + CurrencyUtils.formatRupee(s.availableBalance) + "\n" +
                    "• 📅 **Days Remaining This Month**: " + s.daysLeft + " days\n" +
                    "• 📉 **Balance After Purchase**: " + CurrencyUtils.formatRupee(afterBalance) + "\n" +
                    "• ⚖️ **Daily Allowance Impact**: " + CurrencyUtils.formatRupee(safeDailyBefore) + "/day ➔ **" + CurrencyUtils.formatRupee(safeDailyAfter) + "/day**\n\n" +
                    verdictEn;
        }
    }

    private static String handleInvestmentProjection(String rawQuery, FinancialSnapshot s, boolean isTanglish) {
        List<Double> nums = extractNumbers(rawQuery);
        if (nums.isEmpty()) {
            double sampleMonthly = s.income > 0 ? Math.round(s.income * 0.20) : 2000.0;
            double fv5 = calcSipFutureValue(sampleMonthly, 12.0, 5);
            return isTanglish
                    ? "📈 **SIP & Wealth Projection**:\n\nNeenga exact amount & years sollunga (e.g., *'2000 monthly sip 5 years'*). Example-ku, month-ku **" + CurrencyUtils.formatRupee(sampleMonthly)
                      + "** 5 years-ku SIP-la potta (@12% return), **" + CurrencyUtils.formatRupee(fv5) + "** kidaikum!"
                    : "📈 **SIP & Wealth Projection**:\n\nGive me an amount and duration (e.g., *'2000 monthly SIP for 5 years'*). For instance, investing **" + CurrencyUtils.formatRupee(sampleMonthly)
                      + "/month** for 5 years at 12% p.a. grows to **" + CurrencyUtils.formatRupee(fv5) + "**!";
        }

        double amount = nums.get(0);
        int years = 5;
        if (nums.size() >= 2) {
            years = Math.max(1, Math.min(40, (int) Math.round(nums.get(1))));
        }

        boolean isDaily = rawQuery.contains("daily") || rawQuery.contains("day") || rawQuery.contains("dhinam");
        boolean isGold = rawQuery.contains("gold") || rawQuery.contains("silver") || rawQuery.contains("thangam");
        double annualRate = isGold ? 10.0 : 12.0;

        double monthlyEquivalent = isDaily ? amount * 30.0 : amount;
        double totalInvested = monthlyEquivalent * 12 * years;
        double futureValue = calcSipFutureValue(monthlyEquivalent, annualRate, years);
        double wealthGain = futureValue - totalInvested;

        String modeLabel = (isDaily ? CurrencyUtils.formatRupee(amount) + "/day (~" + CurrencyUtils.formatRupee(monthlyEquivalent) + "/mo)" : CurrencyUtils.formatRupee(amount) + "/month")
                + (isGold ? " in Digital Gold (~10% p.a.)" : " in Mutual Fund SIP (~12% p.a.)");

        if (isTanglish) {
            return "📈 **Nootam AI Wealth Projection (" + years + " Years)**:\n\n" +
                    "• 🪙 **Plan**: " + modeLabel + "\n" +
                    "• 💰 **Neenga Poda Pora Total Kaasu**: " + CurrencyUtils.formatRupee(totalInvested) + "\n" +
                    "• 🚀 **Estimated Profit (Compounding)**: +" + CurrencyUtils.formatRupee(wealthGain) + "\n" +
                    "• 🏆 **Final Maturity Value**: **" + CurrencyUtils.formatRupee(futureValue) + "**\n\n" +
                    "💡 **Insight**: " + (s.availableBalance >= monthlyEquivalent
                            ? "Unga current balance-la idha comfortable-ah AutoPay-la start pannalam!"
                            : "Chinna amount-la irundhu start panni salary koodum bodhu step-up pannunga!");
        } else {
            return "📈 **Nootam AI Compounding Projection (" + years + " Years)**:\n\n" +
                    "• 🪙 **Plan**: " + modeLabel + "\n" +
                    "• 💰 **Total Amount Invested**: " + CurrencyUtils.formatRupee(totalInvested) + "\n" +
                    "• 🚀 **Estimated Wealth Gain**: +" + CurrencyUtils.formatRupee(wealthGain) + "\n" +
                    "• 🏆 **Projected Value**: **" + CurrencyUtils.formatRupee(futureValue) + "**\n\n" +
                    "💡 **Insight**: " + (s.availableBalance >= monthlyEquivalent
                            ? "You have room in your current budget to automate this right away via AutoPay!"
                            : "Start small and increase your SIP by 10% every year as your income grows.");
        }
    }

    private static double calcSipFutureValue(double monthlyAmount, double annualRatePercent, int years) {
        double r = (annualRatePercent / 100.0) / 12.0;
        int n = years * 12;
        if (r <= 0) return monthlyAmount * n;
        return monthlyAmount * ((Math.pow(1 + r, n) - 1) / r) * (1 + r);
    }

    private static String handleBudgetSplitReasoning(String rawQuery, FinancialSnapshot s, boolean isTanglish) {
        List<Double> nums = extractNumbers(rawQuery);
        double salary = !nums.isEmpty() ? nums.get(0) : s.income;

        if (salary <= 0) {
            return isTanglish
                    ? "💡 Unga salary amount sollunga (e.g., *'30000 salary epdi split panradhu?'*), naan 50/30/20 rule padi exact-ah pirichu solren!"
                    : "💡 Share your monthly income (e.g., *'How to split 30000 salary?'*), and I'll build an exact 50/30/20 rupee plan for you!";
        }

        double needs = salary * 0.50;
        double wants = salary * 0.30;
        double wealth = salary * 0.20;

        if (isTanglish) {
            String compareNote = (s.income > 0 && Math.abs(salary - s.income) < 1.0)
                    ? "\n📊 **Reality Check**: Indha month neenga already **" + CurrencyUtils.formatRupee(s.expense) + "** spend & **" + CurrencyUtils.formatRupee(s.savings) + "** save pannirukeenga."
                    : "";
            return "🧠 **Personalized Budget Plan for " + CurrencyUtils.formatRupee(salary) + "**:\n\n" +
                    "• 🏠 **50% Needs (Rent, Groceries, Bills)**: **" + CurrencyUtils.formatRupee(needs) + "**\n" +
                    "• 🎉 **30% Wants (Food out, Shopping, Fun)**: **" + CurrencyUtils.formatRupee(wants) + "**\n" +
                    "• 🚀 **20% Savings & Wealth (SIP + Gold AutoPay)**: **" + CurrencyUtils.formatRupee(wealth) + "** *(" + CurrencyUtils.formatRupee(wealth / 30.0) + "/day)*" +
                    compareNote + "\n\n" +
                    "💡 **Nootam AI Tip**: Salary vandha day-le **" + CurrencyUtils.formatRupee(wealth) + "**-ah AutoPay or SIP-la lock pannidunga!";
        } else {
            String compareNote = (s.income > 0 && Math.abs(salary - s.income) < 1.0)
                    ? "\n📊 **Reality Check**: So far this month you've spent **" + CurrencyUtils.formatRupee(s.expense) + "** and invested **" + CurrencyUtils.formatRupee(s.savings) + "**."
                    : "";
            return "🧠 **Personalized 50/30/20 Budget Plan for " + CurrencyUtils.formatRupee(salary) + "**:\n\n" +
                    "• 🏠 **50% Essentials / Needs**: **" + CurrencyUtils.formatRupee(needs) + "**\n" +
                    "• 🎉 **30% Lifestyle / Wants**: **" + CurrencyUtils.formatRupee(wants) + "**\n" +
                    "• 🚀 **20% Mandatory Wealth / Investments**: **" + CurrencyUtils.formatRupee(wealth) + "** *(" + CurrencyUtils.formatRupee(wealth / 30.0) + "/day)*" +
                    compareNote + "\n\n" +
                    "💡 **Tip**: Automate that **" + CurrencyUtils.formatRupee(wealth) + "** using Monthly AutoPay right after payday.";
        }
    }

    private static String detectQueriedCategory(String q) {
        if (q.contains("food") || q.contains("dining") || q.contains("swiggy") || q.contains("zomato") || q.contains("tea") || q.contains("sapadu") || q.contains("snacks")) {
            return "Food & Dining";
        } else if (q.contains("transport") || q.contains("petrol") || q.contains("travel") || q.contains("bus") || q.contains("auto") || q.contains("uber") || q.contains("ola")) {
            return "Transportation";
        } else if (q.contains("shopping") || q.contains("dress") || q.contains("amazon") || q.contains("flipkart")) {
            return "Shopping";
        } else if (q.contains("bill") || q.contains("recharge") || q.contains("wifi") || q.contains("rent") || q.contains("eb")) {
            return "Bills & Utilities";
        } else if (q.contains("entertainment") || q.contains("movie") || q.contains("cinema") || q.contains("ott") || q.contains("netflix")) {
            return "Entertainment";
        } else if (q.contains("health") || q.contains("hospital") || q.contains("medical") || q.contains("medicine")) {
            return "Healthcare";
        } else if (q.contains("education") || q.contains("college") || q.contains("book") || q.contains("course") || q.contains("fees")) {
            return "Education";
        }
        return null;
    }

    private static String handleCategoryDeepDive(String targetCategory, FinancialSnapshot s, boolean isTanglish) {
        double catTotal = 0.0;
        int catCount = 0;
        for (CategorySpending cs : s.topCategories) {
            if (targetCategory.equalsIgnoreCase(cs.getCategory())) {
                catTotal = cs.getTotalAmount();
                catCount = cs.getTransactionCount();
                break;
            }
        }

        if (catTotal <= 0) {
            return isTanglish
                    ? "📊 Indha month **" + targetCategory + "**-la neenga innum yentha selavum pannala! Super control 👍"
                    : "📊 You have ₹0 logged under **" + targetCategory + "** so far this month! Great discipline 👍";
        }

        double pct = s.expense > 0 ? (catTotal / s.expense) * 100.0 : 0.0;
        StringBuilder topItems = new StringBuilder();
        int added = 0;
        for (Transaction t : s.sortedExpenses) {
            if (targetCategory.equalsIgnoreCase(t.getCategory())) {
                if (added > 0) topItems.append(", ");
                topItems.append(t.getTitle()).append(" (").append(CurrencyUtils.formatRupee(t.getAmount())).append(")");
                added++;
                if (added >= 3) break;
            }
        }

        if (isTanglish) {
            return "🔍 **" + targetCategory + " — Indha Month Detail Analysis**:\n\n" +
                    "• 💸 **Total Spent**: **" + CurrencyUtils.formatRupee(catTotal) + "** (" + catCount + " transactions)\n" +
                    "• 📊 **Share of Total Spending**: " + String.format(Locale.getDefault(), "%.1f%%", pct) + "\n" +
                    (topItems.length() > 0 ? "• 🧾 **Top Items**: " + topItems + "\n" : "") +
                    "\n💡 **Nootam AI Insight**: " + (pct > 30.0
                            ? "Unga total selavu-la " + String.format(Locale.getDefault(), "%.0f%%", pct) + " idhulaye poguthu! Konjam control panna nalla savings kidaikum."
                            : "Idhu healthy limit-kulla irukku. Analytics tab-la indha category tap panna full list paarkalam!");
        } else {
            return "🔍 **" + targetCategory + " — Monthly Deep Dive**:\n\n" +
                    "• 💸 **Total Spent**: **" + CurrencyUtils.formatRupee(catTotal) + "** across " + catCount + " transactions\n" +
                    "• 📊 **Share of Expenses**: " + String.format(Locale.getDefault(), "%.1f%%", pct) + "\n" +
                    (topItems.length() > 0 ? "• 🧾 **Major Spends**: " + topItems + "\n" : "") +
                    "\n💡 **Insight**: " + (pct > 30.0
                            ? "Over 30% of your monthly spending goes here. Trimming this by 15% frees up " + CurrencyUtils.formatRupee(catTotal * 0.15) + "!"
                            : "This category looks well balanced. Tap this category inside Analytics anytime for full item details.");
        }
    }

    private static String handleDeepFinancialAnalysis(FinancialSnapshot s, boolean isTanglish) {
        String topCatLineEn = "No expenses logged yet.";
        String topCatLineTa = "Innum selavu edhuvum log pannala.";
        if (!s.topCategories.isEmpty()) {
            CategorySpending top1 = s.topCategories.get(0);
            double pct1 = s.expense > 0 ? (top1.getTotalAmount() / s.expense) * 100.0 : 0.0;
            topCatLineEn = top1.getCategory() + " (" + CurrencyUtils.formatRupee(top1.getTotalAmount()) + ", " + String.format(Locale.getDefault(), "%.0f%%", pct1) + ")";
            topCatLineTa = top1.getCategory() + " (" + CurrencyUtils.formatRupee(top1.getTotalAmount()) + ", " + String.format(Locale.getDefault(), "%.0f%%", pct1) + ")";
            if (s.topCategories.size() > 1) {
                CategorySpending top2 = s.topCategories.get(1);
                topCatLineEn += " & " + top2.getCategory() + " (" + CurrencyUtils.formatRupee(top2.getTotalAmount()) + ")";
                topCatLineTa += " & " + top2.getCategory() + " (" + CurrencyUtils.formatRupee(top2.getTotalAmount()) + ")";
            }
        }

        String momLineEn = "";
        String momLineTa = "";
        if (s.prevExpense > 0 && s.expense > 0) {
            double diff = s.expense - s.prevExpense;
            double diffPct = (Math.abs(diff) / s.prevExpense) * 100.0;
            if (diff > 0) {
                momLineEn = "\n• 📈 **Vs Last Month**: Spending is **" + String.format(Locale.getDefault(), "%.0f%%", diffPct) + " higher** than last month (" + CurrencyUtils.formatRupeeCompact(s.prevExpense) + ").";
                momLineTa = "\n• 📈 **Pona Matham Comparison**: Last month (" + CurrencyUtils.formatRupeeCompact(s.prevExpense) + ") vida **" + String.format(Locale.getDefault(), "%.0f%%", diffPct) + " athigam** selavu pannirukeenga.";
            } else {
                momLineEn = "\n• 📉 **Vs Last Month**: Great! Spending is **" + String.format(Locale.getDefault(), "%.0f%%", diffPct) + " lower** than last month (" + CurrencyUtils.formatRupeeCompact(s.prevExpense) + ").";
                momLineTa = "\n• 📉 **Pona Matham Comparison**: Super! Last month (" + CurrencyUtils.formatRupeeCompact(s.prevExpense) + ") vida **" + String.format(Locale.getDefault(), "%.0f%%", diffPct) + " kammiya** selavu pannirukeenga!";
            }
        }

        String biggestTxLine = "";
        if (!s.sortedExpenses.isEmpty()) {
            Transaction biggest = s.sortedExpenses.get(0);
            biggestTxLine = biggest.getTitle() + " (" + CurrencyUtils.formatRupee(biggest.getAmount()) + ")";
        }

        String healthVerdictEn;
        String healthVerdictTa;
        if (s.income > 0 && s.savingsRate >= 20.0 && s.availableBalance > 1000) {
            healthVerdictEn = "🌟 **Strong Health**: You're hitting the 20% wealth rule AND keeping a healthy daily budget!";
            healthVerdictTa = "🌟 **Super Financial Health**: Neenga 20% wealth rule-um follow pandreenga, daily balance-um safe-ah irukku!";
        } else if (s.availableBalance <= 0) {
            healthVerdictEn = "⚠️ **Alert**: Expenses + investments exceed current income. Pause non-essential buys and collect any pending friend loans.";
            healthVerdictTa = "⚠️ **Attention Needed**: Available balance tight-ah irukku. Extra shopping stop pannittu friends kitta pending kadan irundha kelunga.";
        } else if (s.income > 0 && s.savingsRate < 10.0) {
            healthVerdictEn = "💡 **Action Plan**: Your savings rate is " + String.format(Locale.getDefault(), "%.1f%%", s.savingsRate) + ". Move ₹50/day into Gold/SIP AutoPay to hit 20%!";
            healthVerdictTa = "💡 **Action Plan**: Unga savings rate ippo " + String.format(Locale.getDefault(), "%.1f%%", s.savingsRate) + " thaan. Daily ₹50 AutoPay start panna savings boost aagum!";
        } else {
            healthVerdictEn = "👍 **Steady Progress**: Stick under **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day** for the remaining " + s.daysLeft + " days to finish the month with a surplus!";
            healthVerdictTa = "👍 **Nalla Track-la Irukeenga**: Remaining " + s.daysLeft + " days-ku daily **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + "** kulla spend panna month end-la surplus irukum!";
        }

        if (isTanglish) {
            return "🧠 **" + s.userName + ", Unga Full Financial Brain Analysis (" + DateUtils.getCurrentMonthName() + ")**:\n\n" +
                    "• 💳 **Spendable Balance**: **" + CurrencyUtils.formatRupee(s.availableBalance) + "**\n" +
                    "• 🛡️ **Safe Daily Limit (" + s.daysLeft + " days left)**: **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + " / day**\n" +
                    "• 🔥 **Current Daily Burn Rate**: " + CurrencyUtils.formatRupee(s.dailyBurnRate) + " / day\n" +
                    "• 🏆 **Top Spending Areas**: " + topCatLineTa +
                    (!biggestTxLine.isEmpty() ? "\n• 🧾 **Biggest Single Expense**: " + biggestTxLine : "") +
                    momLineTa +
                    (s.pendingLent > 0 ? "\n• 🤝 **Pending Lent (To Collect)**: " + CurrencyUtils.formatRupee(s.pendingLent) : "") +
                    (s.pendingBorrowed > 0 ? "\n• 💼 **Holding for Friends (Do Not Spend)**: " + CurrencyUtils.formatRupee(s.pendingBorrowed) : "") +
                    "\n\n" + healthVerdictTa;
        } else {
            return "🧠 **" + s.userName + "'s Full Financial Diagnosis (" + DateUtils.getCurrentMonthName() + ")**:\n\n" +
                    "• 💳 **Spendable Balance**: **" + CurrencyUtils.formatRupee(s.availableBalance) + "**\n" +
                    "• 🛡️ **Safe Daily Spend (" + s.daysLeft + " days left)**: **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + " / day**\n" +
                    "• 🔥 **Current Daily Burn Rate**: " + CurrencyUtils.formatRupee(s.dailyBurnRate) + " / day\n" +
                    "• 🏆 **Top Expense Drivers**: " + topCatLineEn +
                    (!biggestTxLine.isEmpty() ? "\n• 🧾 **Largest Single Expense**: " + biggestTxLine : "") +
                    momLineEn +
                    (s.pendingLent > 0 ? "\n• 🤝 **Pending Loans to Collect**: " + CurrencyUtils.formatRupee(s.pendingLent) : "") +
                    (s.pendingBorrowed > 0 ? "\n• 💼 **Friend-Held Money (Reserved)**: " + CurrencyUtils.formatRupee(s.pendingBorrowed) : "") +
                    "\n\n" + healthVerdictEn;
        }
    }

    private static String handleSmartContextualFallback(String rawQuery, FinancialSnapshot s, boolean isTanglish) {
        List<Double> nums = extractNumbers(rawQuery);
        if (!nums.isEmpty()) {
            double amt = nums.get(0);
            double pctOfBalance = s.availableBalance > 0 ? (amt / s.availableBalance) * 100.0 : 0.0;
            if (isTanglish) {
                return "🤔 **" + CurrencyUtils.formatRupee(amt) + "** pathi kekkureengala?\n\n" +
                        "• Unga current available balance (**" + CurrencyUtils.formatRupee(s.availableBalance) + "**)-la idhu **"
                        + (s.availableBalance > 0 ? String.format(Locale.getDefault(), "%.0f%%", pctOfBalance) : "100%+") + "**.\n" +
                        "• **Purchase panna**: Idha spend panna daily budget **" + CurrencyUtils.formatRupee(Math.max(0, (s.availableBalance - amt) / s.daysLeft)) + "/day** aagum.\n" +
                        "• **SIP-la invest panna (5 yrs @12%)**: **" + CurrencyUtils.formatRupee(calcSipFutureValue(amt, 12.0, 5)) + "** aagum!\n\n" +
                        "Enna plan pandreenga nu konjam clear-ah kelunga (e.g., *'Can I spend " + (long) amt + "?'* or *'" + (long) amt + " SIP 5 years'*).";
            } else {
                return "🤔 Looking at **" + CurrencyUtils.formatRupee(amt) + "** relative to your live finances:\n\n" +
                        "• Against your spendable balance (**" + CurrencyUtils.formatRupee(s.availableBalance) + "**), that's **"
                        + (s.availableBalance > 0 ? String.format(Locale.getDefault(), "%.0f%%", pctOfBalance) : "over 100%") + "**.\n" +
                        "• **If spent today**: Remaining daily limit becomes **" + CurrencyUtils.formatRupee(Math.max(0, (s.availableBalance - amt) / s.daysLeft)) + "/day**.\n" +
                        "• **If invested monthly (5 yrs @12% SIP)**: Grows to **" + CurrencyUtils.formatRupee(calcSipFutureValue(amt, 12.0, 5)) + "**!\n\n" +
                        "Ask me specifically like *'Can I buy something for " + (long) amt + "?'* or *'Split " + (long) amt + " salary'*!";
            }
        }

        String pulseTa = s.expense > 0 || s.income > 0
                ? "\n\n📊 **Quick Pulse**: Unga live balance **" + CurrencyUtils.formatRupee(s.availableBalance) + "**, daily safe limit **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day**."
                : "";
        String pulseEn = s.expense > 0 || s.income > 0
                ? "\n\n📊 **Quick Pulse**: Your spendable balance is **" + CurrencyUtils.formatRupee(s.availableBalance) + "** (**" + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day** safe limit)."
                : "";

        return isTanglish
                ? "Naa unga personal finance brain **Nootam AI** 🤖" + pulseTa + "\n\nEnkitta neenga real financial questions-um kekkalam:\n\n" +
                  "• 🧠 *'Analyze my month'* / *'En kaasu enga poguthu?'*\n" +
                  "• 🛍️ *'2500 ku dress vaangalama?'*\n" +
                  "• 📈 *'1000 monthly SIP 5 years evlo aagum?'*\n" +
                  "• 💼 *'30000 salary epdi split panradhu?'*\n" +
                  "• 🍔 *'Food la evlo selavu panniruken?'*\n" +
                  "• 🤝 *'Friends kadan & hold status enna?'*"
                : "I'm **Nootam AI**, your personal finance strategist 🤖" + pulseEn + "\n\nYou can ask me analytical questions like:\n\n" +
                  "• 🧠 *'Analyze my spending and financial health this month'*\n" +
                  "• 🛍️ *'Can I spend ₹2,000 right now?'*\n" +
                  "• 📈 *'How much will ₹1,500 monthly SIP grow in 5 years?'*\n" +
                  "• 💼 *'How should I split a ₹30,000 salary?'*\n" +
                  "• 🍔 *'How much have I spent on Food?'*\n" +
                  "• 🤝 *'Show my friend loans and held money'*";
    }

    private static List<Double> extractNumbers(String text) {
        List<Double> result = new ArrayList<>();
        if (text == null) return result;
        String cleaned = text.replace(",", "");
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(k|lakh|lakhs|l)?").matcher(cleaned);
        while (m.find()) {
            try {
                double val = Double.parseDouble(m.group(1));
                String suffix = m.group(2);
                if ("k".equals(suffix)) val *= 1000.0;
                else if ("lakh".equals(suffix) || "lakhs".equals(suffix) || "l".equals(suffix)) val *= 100000.0;
                result.add(val);
            } catch (Exception ignored) {}
        }
        return result;
    }

    // ==================== EXISTING CORE HANDLERS (UPGRADED WITH LIVE INSIGHTS) ====================

    private static String handleLiveBalance(TransactionDao dao, String userName, FinancialSnapshot s, boolean isTanglish) {
        if (isTanglish) {
            String advice = s.availableBalance > 10000
                    ? "🌟 Super " + userName + "! Unga balance healthy-ah irukku. Daily safe spend **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day**!"
                    : s.availableBalance > 2000
                    ? "👍 Good balance! Remaining " + s.daysLeft + " days-ku daily **" + CurrencyUtils.formatRupee(s.safeDailyBudget) + "** kulla spend pannunga."
                    : "⚠️ Balance tight-ah irukku. Extra shopping & outside food control pannunga!";

            return "📊 **" + userName + ", Ungaloda Live Financial Status (" + DateUtils.getCurrentMonthName() + ")**:\n\n" +
                    "• 💳 **Kaila Iruka Available Balance**: **" + CurrencyUtils.formatRupee(s.availableBalance) + "**\n" +
                    "• 🟢 **Indha Month Income**: +" + CurrencyUtils.formatRupee(s.income) + "\n" +
                    "• 🔵 **Saved & Invested (Wealth)**: " + CurrencyUtils.formatRupee(s.savings) + " 🪙\n" +
                    "• 🔴 **Total Selavu (Spent)**: -" + CurrencyUtils.formatRupee(s.expense) + "\n" +
                    (s.pendingLent > 0 ? "• 🤝 **Friends-ku Kudutha Kadan (Pending)**: -" + CurrencyUtils.formatRupee(s.pendingLent) + " *(Thirumba vandha balance-la add aagidum)*\n" : "") +
                    (s.pendingBorrowed > 0 ? "• 💼 **Friends Vachiko-nu Thandha Kaasu**: " + CurrencyUtils.formatRupee(s.pendingBorrowed) + " *(Separate-ah irukku)*\n" : "") +
                    "\n💡 **Personal Insight**: " + advice;
        } else {
            return "📊 **Live Financial Summary for " + userName + " (" + DateUtils.getCurrentMonthName() + ")**:\n\n" +
                    "• 💳 **Available to Spend**: **" + CurrencyUtils.formatRupee(s.availableBalance) + "**\n" +
                    "• 🛡️ **Safe Daily Limit (" + s.daysLeft + " days left)**: " + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day\n" +
                    "• 🟢 **Monthly Income**: +" + CurrencyUtils.formatRupee(s.income) + "\n" +
                    "• 🔵 **Wealth Created (Saved/Invested)**: " + CurrencyUtils.formatRupee(s.savings) + "\n" +
                    "• 🔴 **Total Expenses**: -" + CurrencyUtils.formatRupee(s.expense) + "\n" +
                    (s.pendingLent > 0 ? "• 🤝 **Pending Loans to Friends**: -" + CurrencyUtils.formatRupee(s.pendingLent) + "\n" : "") +
                    (s.pendingBorrowed > 0 ? "• 💼 **Holding Safely for Friends**: " + CurrencyUtils.formatRupee(s.pendingBorrowed) + "\n" : "") +
                    "\n💡 **Tip**: " + (s.income > 0 ? "You've invested " + String.format(Locale.getDefault(), "%.1f%%", s.savingsRate) + " of your income into wealth assets this month! 🚀" : "Log your salary to track your exact savings rate.");
        }
    }

    private static String handleAutoPayGoldStatus(TransactionDao dao, AutoPayDao apDao, FinancialSnapshot s, boolean isTanglish) {
        int activeCount = s.activeAutoPayRules.size();
        double dailyCommitted = s.dailyAutoPayCommitted;
        double monthlyTotal = 0.0;
        StringBuilder scheduleLines = new StringBuilder();
        for (AutoPayRule r : s.activeAutoPayRules) {
            if (AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(r.getFrequency())) {
                monthlyTotal += r.getAmount();
                scheduleLines.append("\n   - ").append(r.getTitle()).append(": ")
                        .append(CurrencyUtils.formatRupee(r.getAmount()))
                        .append(" (Every ").append(AutoPayEngine.formatDayOrdinal(r.getDeductionDay())).append(")");
            } else {
                scheduleLines.append("\n   - ").append(r.getTitle()).append(": ")
                        .append(CurrencyUtils.formatRupee(r.getAmount())).append(" / day");
            }
        }
        double yearlyEstimate = (dailyCommitted * 365.0) + (monthlyTotal * 12.0);

        if (isTanglish) {
            return "⚡ **Ungaloda AutoPay & Gold/Silver Status**:\n\n" +
                    "• 🪙 **Active AutoPay Rules**: " + activeCount + " running" + scheduleLines + "\n" +
                    "• 💰 **Daily Auto-Investment**: " + CurrencyUtils.formatRupee(dailyCommitted) + " / day\n" +
                    "• 📈 **Indha Month Total Wealth Saved**: " + CurrencyUtils.formatRupee(s.savings) + "\n" +
                    (yearlyEstimate > 0 ? "• 🚀 **1 Year Projected Savings**: ~**" + CurrencyUtils.formatRupee(yearlyEstimate) + "**\n" : "") +
                    "\n💡 **Nootam AI Tip**: Monthly salary date-ku next day-ah Monthly AutoPay set panna miss aagama wealth grow aagum!";
        } else {
            return "⚡ **Your AutoPay & Gold/Silver Automation Status**:\n\n" +
                    "• 🪙 **Active AutoPay Rules**: " + activeCount + " active" + scheduleLines + "\n" +
                    "• 💰 **Daily Auto-Deduction**: " + CurrencyUtils.formatRupee(dailyCommitted) + " / day\n" +
                    "• 📈 **Total Wealth Accumulated This Month**: " + CurrencyUtils.formatRupee(s.savings) + "\n" +
                    (yearlyEstimate > 0 ? "• 🚀 **1-Year Automated Contribution**: ~**" + CurrencyUtils.formatRupee(yearlyEstimate) + "**\n" : "") +
                    "\n💡 **Tip**: You can pick any exact monthly deduction day (1st–31st) inside the AutoPay sheet!";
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
                    borrowers.append(name).append(" (").append(CurrencyUtils.formatRupee(t.getRemainingAmount())).append(")");
                }
            }
        }

        StringBuilder heldFromFriends = new StringBuilder();
        if (borrowedList != null) {
            for (Transaction t : borrowedList) {
                if (Transaction.STATUS_PENDING.equals(t.getLoanStatus())) {
                    if (heldFromFriends.length() > 0) heldFromFriends.append(", ");
                    String name = t.getBorrowerName() != null && !t.getBorrowerName().isEmpty() ? t.getBorrowerName() : t.getTitle();
                    heldFromFriends.append(name).append(" (").append(CurrencyUtils.formatRupee(t.getRemainingAmount())).append(")");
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

    private static String handleTopSpendingCategory(TransactionDao dao, FinancialSnapshot s, boolean isTanglish) {
        if (s.expense <= 0) {
            return isTanglish
                    ? "📊 Indha month neenga innum perusa selavu pannala! Super control 👍"
                    : "📊 You haven't logged any major expenses this month yet! Great control 👍";
        }

        StringBuilder catLines = new StringBuilder();
        int max = Math.min(3, s.topCategories.size());
        for (int i = 0; i < max; i++) {
            CategorySpending cs = s.topCategories.get(i);
            double pct = (cs.getTotalAmount() / s.expense) * 100.0;
            catLines.append("\n").append(i + 1).append(". **").append(cs.getCategory()).append("**: ")
                    .append(CurrencyUtils.formatRupee(cs.getTotalAmount()))
                    .append(" (").append(String.format(Locale.getDefault(), "%.0f%%", pct)).append(")");
        }

        if (isTanglish) {
            return "📊 **Indha Month Top Spending Breakdown**:\n\n" +
                    "• 🔴 **Total Selavu**: **" + CurrencyUtils.formatRupee(s.expense) + "**\n" +
                    "• 🏷️ **Top Categories**:" + catLines + "\n\n" +
                    "💡 **Tip**: **Analytics Tab**-la entha category-ayum tap panna, adhula enna enna items vaangunom nu full list paarkalam!";
        } else {
            return "📊 **This Month Top Expense Breakdown**:\n\n" +
                    "• 🔴 **Total Spent**: **" + CurrencyUtils.formatRupee(s.expense) + "**\n" +
                    "• 🏷️ **Top Categories**:" + catLines + "\n\n" +
                    "💡 **Tip**: Tap any slice or category inside the **Analytics Tab** to inspect every individual expense inside it!";
        }
    }

    private static String handleSavingsAdvice(TransactionDao dao, FinancialSnapshot s, boolean isTanglish) {
        String customTipTa = "";
        String customTipEn = "";
        if (!s.topCategories.isEmpty()) {
            CategorySpending top = s.topCategories.get(0);
            customTipTa = "\n🎯 **Unga Live Data Insight**: Indha month **" + top.getCategory() + "**-la mattum **" + CurrencyUtils.formatRupee(top.getTotalAmount()) + "** selavu pannirukeenga. Idhula 20% kuraicha **" + CurrencyUtils.formatRupee(top.getTotalAmount() * 0.20) + "** instant savings!";
            customTipEn = "\n🎯 **Your Live Data Insight**: Your top spend this month is **" + top.getCategory() + "** (**" + CurrencyUtils.formatRupee(top.getTotalAmount()) + "**). Cutting it by 20% saves **" + CurrencyUtils.formatRupee(top.getTotalAmount() * 0.20) + "** right away!";
        }

        if (isTanglish) {
            return "💰 **Kaasu Save panna Nootam AI-oda Smart Tips**:" + customTipTa + "\n\n" +
                    "1. **50/30/20 Rule**: 50% Needs, 30% Wants, 20% Compulsory Savings!\n" +
                    "2. **Pay Yourself First**: Salary vandha first morning-ve 20% savings/SIP-ku anupirunga.\n" +
                    "3. **24 Hours Rule**: ₹1,000 mela iruka unnecessary shopping-ku 24 hours wait panni yosinga.\n" +
                    "4. **AutoPay Lock**: Daily ₹50 Gold/Silver or Monthly SIP date fix panni auto-invest pannunga 🪙";
        } else {
            return "💰 **Smart Wealth Habits Tailored for You**:" + customTipEn + "\n\n" +
                    "1. **The 50/30/20 Rule**: Allocate 50% to Needs, 30% to Lifestyle, and 20% to Wealth Investments.\n" +
                    "2. **Pay Yourself First**: Invest 20% the moment your salary credits, before spending on anything else.\n" +
                    "3. **The 24-Hour Rule**: Wait 24 hours before making any impulse purchase above ₹1,000.\n" +
                    "4. **Automate Micro-Savings**: Use MoneyNootam's Daily/Monthly AutoPay to accumulate Gold & SIPs steadily.";
        }
    }

    private static String handleGreetings(String userName, FinancialSnapshot s, boolean isTanglish) {
        if (isTanglish) {
            String pulse = (s.income > 0 || s.expense > 0)
                    ? "\n📊 *Quick Update: Unga available balance ippo **" + CurrencyUtils.formatRupee(s.availableBalance) + "** (Daily limit: " + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day).*\n"
                    : "";
            return "Vanakkam " + userName + "! 👋 Naa unga personal finance brain **Nootam AI** 🤖" + pulse + "\n" +
                    "Enkitta neenga yenna venalum kekkalam:\n" +
                    "• *'Analyze my month'* / *'En kaasu enga poguthu?'*\n" +
                    "• *'2000 ku dress vaangalama?'*\n" +
                    "• *'expenses la 200 for food in blinkit'*\n" +
                    "• *'income 15000 salary'* / *'lent 500 to ramesh'*\n" +
                    "• *'1000 monthly sip 5 years evlo aagum?'*\n" +
                    "• *'Friends ku kudutha kadan & hold status enna?'*\n\n" +
                    "Solunga, innaiku epdi help pannalam? 😊";
        } else {
            String pulse = (s.income > 0 || s.expense > 0)
                    ? "\n📊 *Quick Pulse: Your spendable balance is **" + CurrencyUtils.formatRupee(s.availableBalance) + "** (Safe daily spend: " + CurrencyUtils.formatRupee(s.safeDailyBudget) + "/day).*\n"
                    : "";
            return "Hello " + userName + "! 👋 I'm **Nootam AI**, your personal finance strategist." + pulse + "\n" +
                    "Here are some smart things you can tell or ask me:\n" +
                    "• *'Analyze my spending and financial health this month'*\n" +
                    "• *'Spent 200 for food in Blinkit'* (I'll log it automatically!)\n" +
                    "• *'Received 25000 salary'* / *'Can I spend ₹2,000?'*\n" +
                    "• *'How much will ₹1,500 monthly SIP grow in 5 years?'*\n" +
                    "• *'Show pending friend loans & held money'*\n\n" +
                    "How can I help you today? 😊";
        }
    }

    // ==================== NATURAL-LANGUAGE TRANSACTION LOGGING ====================

    private static boolean containsQuestionOrAnalysisMarker(String q) {
        return q.contains("?") || q.contains("evlo") || q.contains("evalo") ||
                q.contains("how ") || q.contains("how much") || q.contains("what ") ||
                q.contains("why ") || q.contains("epdi") || q.contains("yeppadi") ||
                q.contains("status") || q.contains("show ") || q.contains("check ") ||
                q.contains("explain") || q.contains("analyze") || q.contains("analyse") ||
                q.contains("compare") || q.contains("summary") || q.contains("breakdown") ||
                q.contains("details") || q.contains("yaar") || q.contains("enga ") ||
                q.contains("ethula") || q.contains("athigam") || q.contains("panniruken") ||
                q.contains("selavu pann") || q.contains("tip") || q.contains("rule");
    }

    private static boolean isTransactionLogIntent(String q) {
        if (containsQuestionOrAnalysisMarker(q)) return false;
        List<Double> nums = extractNumbers(q);
        if (nums.isEmpty() || nums.get(0) <= 0) return false;

        boolean hasExplicitVerb = q.contains("add ") || q.contains("log ") || q.contains("record ") ||
                q.contains("note ") || q.contains("entry") || q.contains("spent") ||
                q.contains("paid") || q.contains("bought") || q.contains("received") ||
                q.contains("credited") || q.contains("earned") || q.contains("got ") ||
                q.contains("saved ") || q.contains("invested") || q.contains("lent ") ||
                q.contains("pannen") || q.contains("panniten") || q.contains("aachu") ||
                q.contains("vandhuchu") || q.contains("kidaichadhu") || q.contains("kuduthen") ||
                q.contains("vachiko") || q.contains("hold ");

        boolean hasTypeBucket = q.contains("expense") || q.contains("income") ||
                q.contains("salary") || q.contains("sambalam") || q.contains("sampalam") ||
                q.contains("saving") || q.contains("selavu") || q.contains("pocket money") ||
                q.contains("freelance") || q.contains("bonus");

        boolean hasPrepositionAndContext = (q.contains(" la ") || q.contains(" for ") ||
                q.contains(" in ") || q.contains(" on ")) &&
                (hasTypeBucket || detectQueriedCategory(q) != null ||
                 q.contains("blinkit") || q.contains("zepto") || q.contains("instamart") ||
                 q.contains("gold") || q.contains("silver") || q.contains("sip"));

        return hasExplicitVerb || hasTypeBucket || hasPrepositionAndContext;
    }

    private static String handleChatTransactionLog(Context context, TransactionDao txDao,
                                                   String originalQuery, String rawQuery,
                                                   FinancialSnapshot snap, boolean isTanglish) {
        List<Double> nums = extractNumbers(rawQuery);
        double amount = nums.get(0);

        String type = detectLogTransactionType(rawQuery);
        String paymentMode = detectLogPaymentMode(rawQuery);
        String category = detectLogCategory(rawQuery, type);
        String friendName = (Transaction.TYPE_LENT.equals(type) || Transaction.TYPE_BORROWED.equals(type))
                ? extractFriendName(originalQuery, rawQuery)
                : "";
        String title = buildCleanTransactionTitle(originalQuery, rawQuery, type, category, friendName);

        long now = System.currentTimeMillis();
        Transaction tx;
        if (Transaction.TYPE_LENT.equals(type) || Transaction.TYPE_BORROWED.equals(type)) {
            tx = new Transaction(
                    title, amount, category, type, now, paymentMode,
                    "Logged via Nootam AI Chat",
                    friendName, Transaction.STATUS_PENDING, 0L
            );
        } else {
            tx = new Transaction(
                    title, amount, category, type, now, paymentMode,
                    "Logged via Nootam AI Chat"
            );
        }

        txDao.insert(tx);
        BackupRestoreManager.autoSaveLocalSnapshot(context);

        double newAvailable = snap.availableBalance;
        if (Transaction.TYPE_INCOME.equals(type)) {
            newAvailable += amount;
        } else if (Transaction.TYPE_EXPENSE.equals(type) || Transaction.TYPE_SAVING.equals(type) || Transaction.TYPE_LENT.equals(type)) {
            newAvailable -= amount;
        }

        String typeBadgeTa;
        String typeBadgeEn;
        if (Transaction.TYPE_INCOME.equals(type)) {
            typeBadgeTa = "🟢 **Income (Varavu) Recorded!**";
            typeBadgeEn = "🟢 **Income Recorded!**";
        } else if (Transaction.TYPE_SAVING.equals(type)) {
            typeBadgeTa = "🔵 **Savings & Wealth Recorded!**";
            typeBadgeEn = "🔵 **Savings Recorded!**";
        } else if (Transaction.TYPE_LENT.equals(type)) {
            typeBadgeTa = "🤝 **Friend Loan (Lent) Recorded!**";
            typeBadgeEn = "🤝 **Lent Loan Recorded!**";
        } else if (Transaction.TYPE_BORROWED.equals(type)) {
            typeBadgeTa = "💼 **Friend Hold (Safe Keep) Recorded!**";
            typeBadgeEn = "💼 **Friend Hold Recorded!**";
        } else {
            typeBadgeTa = "🔴 **Expense (Selavu) Recorded!**";
            typeBadgeEn = "🔴 **Expense Recorded!**";
        }

        if (isTanglish) {
            return "✅ " + typeBadgeTa + "\n\n" +
                    "• 📝 **Title**: " + title + "\n" +
                    "• 💰 **Amount**: **" + CurrencyUtils.formatRupee(amount) + "**\n" +
                    "• 🏷️ **Category**: " + category + "\n" +
                    "• 💳 **Mode**: " + paymentMode + "\n" +
                    (!friendName.isEmpty() ? "• 👤 **Friend**: " + friendName + " *(Pending)*\n" : "") +
                    "• 📊 **Updated Available Balance**: **" + CurrencyUtils.formatRupee(newAvailable) + "**" +
                    (Transaction.TYPE_BORROWED.equals(type)
                            ? "\n• 💼 **Total Holding for Friends**: " + CurrencyUtils.formatRupee(snap.pendingBorrowed + amount)
                            : "") +
                    "\n\n✨ *Account-la save aagiduchu! Home or History-la paarkalam; edit panna card-ah tap pannunga.*";
        } else {
            return "✅ " + typeBadgeEn + "\n\n" +
                    "• 📝 **Title**: " + title + "\n" +
                    "• 💰 **Amount**: **" + CurrencyUtils.formatRupee(amount) + "**\n" +
                    "• 🏷️ **Category**: " + category + "\n" +
                    "• 💳 **Payment Mode**: " + paymentMode + "\n" +
                    (!friendName.isEmpty() ? "• 👤 **Friend**: " + friendName + " *(Pending)*\n" : "") +
                    "• 📊 **Updated Available Balance**: **" + CurrencyUtils.formatRupee(newAvailable) + "**" +
                    (Transaction.TYPE_BORROWED.equals(type)
                            ? "\n• 💼 **Total Holding for Friends**: " + CurrencyUtils.formatRupee(snap.pendingBorrowed + amount)
                            : "") +
                    "\n\n✨ *Saved to your account! Check Home or History anytime, or tap the card to edit.*";
        }
    }

    private static String detectLogTransactionType(String q) {
        if (q.contains("vachiko") || q.contains("friend hold") || q.contains("hold ") || q.contains("safe keep") || q.contains("gave me to hold")) {
            return Transaction.TYPE_BORROWED;
        }
        if (q.contains("lent") || q.contains("loan to") || q.contains("kadan kuduthen") || (q.contains("gave") && q.contains("loan"))) {
            return Transaction.TYPE_LENT;
        }
        if (q.contains("income") || q.contains("received") || q.contains("credited") || q.contains("earned") ||
                q.contains("salary") || q.contains("sambalam") || q.contains("sampalam") ||
                q.contains("pocket money") || q.contains("freelance") || q.contains("bonus") ||
                q.contains("vandhuchu") || q.contains("kidaichadhu")) {
            return Transaction.TYPE_INCOME;
        }
        if (q.contains("saving") || q.contains("saved") || q.contains("invested") ||
                q.contains("sip") || q.contains("mutual fund") || q.contains("gold") ||
                q.contains("silver") || q.contains("fixed deposit") || q.contains("ppf")) {
            return Transaction.TYPE_SAVING;
        }
        return Transaction.TYPE_EXPENSE;
    }

    private static String detectLogPaymentMode(String q) {
        if (q.contains("cash")) return "Cash";
        if (q.contains("card") || q.contains("credit") || q.contains("debit")) return "Credit / Debit Card";
        if (q.contains("bank") || q.contains("neft") || q.contains("imps") || q.contains("transfer")) return "Bank Transfer";
        return "UPI / GPay";
    }

    private static String detectLogCategory(String q, String type) {
        if (Transaction.TYPE_INCOME.equals(type)) {
            if (q.contains("salary") || q.contains("sambalam") || q.contains("sampalam")) return "Salary";
            if (q.contains("pocket")) return "Pocket Money";
            if (q.contains("freelance") || q.contains("project") || q.contains("side")) return "Freelance / Side Project";
            if (q.contains("return") || q.contains("interest") || q.contains("dividend")) return "Investment Returns";
            if (q.contains("gift") || q.contains("bonus")) return "Gifts / Bonus";
            return "Other Income";
        }
        if (Transaction.TYPE_SAVING.equals(type)) {
            if (q.contains("gold") || q.contains("silver") || q.contains("thangam") || q.contains("velli")) return "Gold & Silver";
            if (q.contains("sip") || q.contains("mutual")) return "SIP & Mutual Funds";
            if (q.contains("stock") || q.contains("share") || q.contains("equity")) return "Stocks & Equities";
            if (q.contains("fd") || q.contains("rd") || q.contains("deposit")) return "Fixed Deposit (FD) / RD";
            if (q.contains("ppf") || q.contains("gov")) return "PPF / Gov Schemes";
            if (q.contains("emergency")) return "Emergency Fund";
            return "Other Savings";
        }
        if (Transaction.TYPE_LENT.equals(type)) {
            if (q.contains("emergency")) return "Emergency Help";
            if (q.contains("split") || q.contains("bill")) return "Group Bill Split";
            if (q.contains("office") || q.contains("colleague")) return "Office Colleague";
            return "Friends & Family";
        }
        if (Transaction.TYPE_BORROWED.equals(type)) {
            if (q.contains("trip") || q.contains("tour")) return "Group Trip Pool";
            if (q.contains("event") || q.contains("fest")) return "Shared Event / Fest";
            if (q.contains("emergency")) return "Emergency Borrow";
            return "Safe Keep (Hold)";
        }

        // Expense category detection (extended for delivery apps & daily merchants)
        if (q.contains("blinkit") || q.contains("zepto") || q.contains("instamart") ||
                q.contains("bigbasket") || q.contains("grocery") || q.contains("groceries") ||
                q.contains("food") || q.contains("dining") || q.contains("swiggy") ||
                q.contains("zomato") || q.contains("tea") || q.contains("coffee") ||
                q.contains("lunch") || q.contains("dinner") || q.contains("breakfast") ||
                q.contains("biryani") || q.contains("sapadu") || q.contains("snacks")) {
            return "Food & Dining";
        }
        String matched = detectQueriedCategory(q);
        return matched != null ? matched : "Other Expense";
    }

    private static String extractFriendName(String originalQuery, String rawQuery) {
        Matcher m = Pattern.compile("\\b(?:to|from|for)\\s+([A-Za-z]+)\\b", Pattern.CASE_INSENSITIVE).matcher(originalQuery);
        while (m.find()) {
            String candidate = m.group(1);
            String lower = candidate.toLowerCase(Locale.ROOT);
            if (!lower.equals("hold") && !lower.equals("safe") && !lower.equals("keep") &&
                    !lower.equals("loan") && !lower.equals("friend") && !lower.equals("me")) {
                return capitalizeWord(candidate);
            }
        }
        return "Friend";
    }

    private static String buildCleanTransactionTitle(String originalQuery, String rawQuery,
                                                     String type, String category, String friendName) {
        if (Transaction.TYPE_LENT.equals(type)) {
            return !friendName.isEmpty() && !"Friend".equals(friendName) ? "Loan to " + friendName : "Loan to Friend";
        }
        if (Transaction.TYPE_BORROWED.equals(type)) {
            return !friendName.isEmpty() && !"Friend".equals(friendName) ? "Held for " + friendName : "Held for Friend";
        }

        String cleaned = originalQuery
                .replaceAll("(?i)\\b\\d+(?:,\\d+)*(?:\\.\\d+)?\\s*(?:k|lakh|lakhs|l)?\\b", " ")
                .replaceAll("[₹.,!?]", " ");

        String[] stopWords = {
                "yennnaku", "yennaku", "enaku", "enakku", "naa", "naan", "yen", "my", "me", "i",
                "add", "log", "record", "note", "entry", "spent", "paid", "bought", "received",
                "credited", "earned", "got", "saved", "invested", "pannen", "panniten", "aachu",
                "vandhuchu", "kidaichadhu", "expenses", "expense", "income", "savings", "saving",
                "selavu", "la", "for", "in", "on", "by", "via", "using", "with", "to", "from",
                "nu", "ku", "da", "bro", "rs", "rupees", "inr", "upi", "gpay", "phonepe", "paytm",
                "cash", "card", "bank", "transfer", "amount", "money", "kaasu", "panam", "the", "a", "an"
        };

        String[] tokens = cleaned.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String tok : tokens) {
            if (tok.isEmpty()) continue;
            String low = tok.toLowerCase(Locale.ROOT);
            boolean isStop = false;
            for (String sw : stopWords) {
                if (sw.equals(low)) {
                    isStop = true;
                    break;
                }
            }
            if (!isStop) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(capitalizeWord(tok));
            }
        }

        String result = sb.toString().trim();
        if (result.isEmpty()) {
            return category;
        }
        if (result.length() > 40) {
            result = result.substring(0, 40).trim();
        }
        return result;
    }

    private static String capitalizeWord(String word) {
        if (word == null || word.isEmpty()) return "";
        if (word.length() == 1) return word.toUpperCase(Locale.ROOT);
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private static boolean containsTamilUnicode(String text) {
        if (text == null) return false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= '\u0B80' && ch <= '\u0BFF') return true;
        }
        return false;
    }

    private static String normalizeVoiceAndTamilInput(String q) {
        if (q == null) return "";
        String s = q;
        // Map common Tamil speech-to-text words into Tanglish/English equivalents
        s = s.replace("செலவு", " selavu ")
             .replace("வருமானம்", " income ")
             .replace("சம்பளம்", " salary ")
             .replace("தங்கம்", " gold ")
             .replace("வெள்ளி", " silver ")
             .replace("கடன்", " kadan ")
             .replace("சாப்பாடு", " food ")
             .replace("உணவு", " food ")
             .replace("பெட்ரோல்", " petrol ")
             .replace("வணக்கம்", " vanakkam ")
             .replace("நன்றி", " nandri ")
             .replace("சேமிப்பு", " saving ")
             .replace("ரூபாய்", " rupees ")
             .replace("எவ்வளவு", " evlo ")
             .replace("இருக்கு", " irukku ")
             .replace("வைத்திரு", " vachiko ")
             .replace("வச்சுக்கோ", " vachiko ");

        // Map spoken number phrases if Speech-to-Text outputs words instead of digits
        s = s.replaceAll("\\bten thousand\\b", "10000")
             .replaceAll("\\bfive thousand\\b", "5000")
             .replaceAll("\\bthree thousand\\b", "3000")
             .replaceAll("\\btwo thousand\\b", "2000")
             .replaceAll("\\b(?:one|a) thousand\\b", "1000")
             .replaceAll("\\bfive hundred\\b", "500")
             .replaceAll("\\bfour hundred\\b", "400")
             .replaceAll("\\bthree hundred\\b", "300")
             .replaceAll("\\btwo hundred\\b", "200")
             .replaceAll("\\b(?:one|a) hundred\\b", "100")
             .replaceAll("\\bfifty\\b", "50")
             .replaceAll("\\btwenty\\b", "20")
             .replaceAll("\\bten\\b", "10");

        return s.replaceAll("\\s+", " ").trim();
    }

    // ==================== INTENT CLASSIFIERS (PRESERVING REFLECTION SIGNATURES) ====================

    private static boolean isAffordabilityQuery(String q) {
        return q.contains("vaangalama") || q.contains("vaangava") || q.contains("edukalama") ||
                q.contains("can i buy") || q.contains("can i spend") || q.contains("afford") ||
                q.contains("spend pannalama") || q.contains("buy ") || q.contains("purchase");
    }

    private static boolean isInvestmentProjectionQuery(String q) {
        boolean hasNumber = !extractNumbers(q).isEmpty();
        boolean hasTimeOrCalc = q.contains("year") || q.contains("varusham") || q.contains("calculate") ||
                q.contains("evlo aagum") || q.contains("grow") || q.contains("projection") || q.contains("compounding return");
        boolean hasInstrument = q.contains("sip") || q.contains("gold") || q.contains("invest") || q.contains("mutual fund");
        return hasNumber && hasTimeOrCalc && hasInstrument;
    }

    private static boolean isBudgetSplitQuery(String q) {
        return (q.contains("split") || q.contains("pangu") || q.contains("plan") || q.contains("allocate")) &&
                (q.contains("salary") || q.contains("sampalam") || q.contains("sambalam") || q.contains("income") || q.contains("budget") || !extractNumbers(q).isEmpty());
    }

    private static boolean isFinancialAnalysisQuery(String q) {
        return q.contains("analyze") || q.contains("analyse") || q.contains("diagnosis") ||
                q.contains("financial health") || q.contains("enka poguthu") || q.contains("enga poguthu") ||
                q.contains("daily budget") || q.contains("daily limit") || q.contains("survive") ||
                q.contains("month end") || q.contains("spending habit") || q.contains("burn rate");
    }

    private static boolean isMonthComparisonQuery(String q) {
        return q.contains("last month") || q.contains("pona matham") || q.contains("previous month") || q.contains("compare");
    }

    private static boolean isTanglishQuery(String q) {
        String[] tanglishKeywords = {
                "yen", "enoda", "kaila", "evlo", "evalo", "irukku", "iruku", "panrathu", "pandrathu",
                "panren", "panniruken", "pannalam", "kaasu", "panam", "selavu", "sambalam", "sampalam",
                "thangam", "velli", "kadan", "kuduthen", "kuduthu", "vangunen", "kudukalam", "podanum",
                "nalla", "solu", "sollu", "solunga", "theriyanum", "pathi", "matham", "vanakkam",
                "macha", "bro", "bhai", "nandri", "paaru", "parunga", "eppadi", "epdi", "enna",
                "ethula", "athigam", "kuraika", "podurathu", "thirumba", "enga", "kuduka", "vaanga", "da",
                "vaangalama", "aagum", "varusham", "pangu", "vachiko", "pannalama", "yosinga",
                "yennaku", "yennnaku", "enaku", "enakku", "pannen", "panniten", "vandhuchu", "aachu"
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
