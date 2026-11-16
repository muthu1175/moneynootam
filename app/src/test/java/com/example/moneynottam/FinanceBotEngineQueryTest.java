package com.example.moneynottam;

import com.example.moneynottam.utils.FinanceBotEngine;
import org.junit.Test;
import java.lang.reflect.Method;
import static org.junit.Assert.*;

/**
 * Unit tests for FinanceBotEngine query classification, Tanglish detection, and normalization logic.
 * Uses reflection to test internal NLP heuristics without modifying production access modifiers.
 */
public class FinanceBotEngineQueryTest {

    private boolean invokeBooleanHelper(String methodName, String query) throws Exception {
        Method method = FinanceBotEngine.class.getDeclaredMethod(methodName, String.class);
        method.setAccessible(true);
        return (boolean) method.invoke(null, query);
    }

    private String invokeStringHelper(String methodName, String query) throws Exception {
        Method method = FinanceBotEngine.class.getDeclaredMethod(methodName, String.class);
        method.setAccessible(true);
        return (String) method.invoke(null, query);
    }

    @Test
    public void testTanglishDetection_positive() throws Exception {
        // Queries containing Tanglish keywords should be recognized as Tanglish
        assertTrue("Query with 'enoda' should be Tanglish",
                invokeBooleanHelper("isTanglishQuery", "enoda balance evlo irukku"));
        assertTrue("Query with 'kadan' should be Tanglish",
                invokeBooleanHelper("isTanglishQuery", "friends ku kadan kuduthen"));
        assertTrue("Query with 'panam' should be Tanglish",
                invokeBooleanHelper("isTanglishQuery", "panam epdi save pandrathu"));
        assertTrue("Query with 'vanakkam' should be Tanglish",
                invokeBooleanHelper("isTanglishQuery", "vanakkam bro"));
    }

    @Test
    public void testTanglishDetection_negative() throws Exception {
        // Pure English queries should not be detected as Tanglish
        assertFalse("Pure English query should not be detected as Tanglish",
                invokeBooleanHelper("isTanglishQuery", "what is my total monthly balance"));
        assertFalse("English query for spending breakdown should not be Tanglish",
                invokeBooleanHelper("isTanglishQuery", "highest expense breakdown"));
    }

    @Test
    public void testLiveBalanceQueryClassification() throws Exception {
        assertTrue(invokeBooleanHelper("isLiveBalanceQuery", "what is my live balance"));
        assertTrue(invokeBooleanHelper("isLiveBalanceQuery", "en kaila evlo balance irukku"));
        assertTrue(invokeBooleanHelper("isLiveBalanceQuery", "how much money do i have"));
        assertTrue(invokeBooleanHelper("isLiveBalanceQuery", "check my financial status"));
    }

    @Test
    public void testAutoPayGoldQueryClassification() throws Exception {
        assertTrue(invokeBooleanHelper("isAutoPayGoldQuery", "autopay status evlo"));
        assertTrue(invokeBooleanHelper("isAutoPayGoldQuery", "daily digital gold invest status"));
        assertTrue(invokeBooleanHelper("isAutoPayGoldQuery", "thangam evlo invest"));
    }

    @Test
    public void testLentKadanQueryClassification() throws Exception {
        assertTrue(invokeBooleanHelper("isLentKadanQuery", "friends ku kadan kuduthen"));
        assertTrue(invokeBooleanHelper("isLentKadanQuery", "show pending lent loans"));
        assertTrue(invokeBooleanHelper("isLentKadanQuery", "how much did friend borrow"));
    }

    @Test
    public void testTopSpendingQueryClassification() throws Exception {
        assertTrue(invokeBooleanHelper("isTopSpendingQuery", "ethula athigam selavu panniruken"));
        assertTrue(invokeBooleanHelper("isTopSpendingQuery", "highest expense category"));
        assertTrue(invokeBooleanHelper("isTopSpendingQuery", "my most spent items breakdown"));
    }

    @Test
    public void testGreetingQueryClassification() throws Exception {
        assertTrue(invokeBooleanHelper("isGreetingQuery", "hi"));
        assertTrue(invokeBooleanHelper("isGreetingQuery", "hello"));
        assertTrue(invokeBooleanHelper("isGreetingQuery", "vanakkam"));
        assertTrue(invokeBooleanHelper("isGreetingQuery", "who are you"));
        assertFalse(invokeBooleanHelper("isGreetingQuery", "what is my gold status"));
    }

    @Test
    public void testThankYouQueryClassification() throws Exception {
        assertTrue(invokeBooleanHelper("isThankYouQuery", "thank you so much"));
        assertTrue(invokeBooleanHelper("isThankYouQuery", "romba nandri"));
        assertTrue(invokeBooleanHelper("isThankYouQuery", "super thanks"));
    }

    @Test
    public void testNormalizeTanglish() throws Exception {
        String input = "epdi panam save pandrathu";
        String normalized = invokeStringHelper("normalizeTanglish", input);

        assertNotNull(normalized);
        assertTrue("Normalized string should replace 'epdi' with 'how'", normalized.contains("how"));
        assertTrue("Normalized string should replace 'panam' with 'money'", normalized.contains("money"));
    }
}
