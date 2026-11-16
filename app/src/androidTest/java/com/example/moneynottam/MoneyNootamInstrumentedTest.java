package com.example.moneynottam;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.InputStream;
import static org.junit.Assert.*;

/**
 * Instrumented tests for MoneyNootam application running on Android runtime / emulator.
 * Tests package identity, application context, and asset resource availability.
 */
@RunWith(AndroidJUnit4.class)
public class MoneyNootamInstrumentedTest {

    @Test
    public void testAppContextPackage() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertNotNull(appContext);
        assertEquals("com.example.moneynottam", appContext.getPackageName());
    }

    @Test
    public void testNootamKnowledgeBaseAssetLoads() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (InputStream is = appContext.getAssets().open("nottam_knowledge_base.json")) {
            assertNotNull("Knowledge base JSON asset must be accessible", is);
            int size = is.available();
            assertTrue("Knowledge base JSON asset should not be empty", size > 0);
        } catch (Exception e) {
            fail("Failed to read nottam_knowledge_base.json from assets: " + e.getMessage());
        }
    }
}
