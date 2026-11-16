package com.example.moneynottam;

import com.example.moneynottam.data.model.ChatMessage;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for ChatMessage model used in Nootam AI personal assistant screen.
 */
public class ChatMessageModelTest {

    @Test
    public void testUserChatMessage() {
        long now = System.currentTimeMillis();
        ChatMessage userMsg = new ChatMessage("en kaila evlo balance irukku?", true, now);

        assertEquals("en kaila evlo balance irukku?", userMsg.getMessage());
        assertTrue(userMsg.isUser());
        assertEquals(now, userMsg.getTimestamp());
    }

    @Test
    public void testBotChatMessage() {
        long now = System.currentTimeMillis();
        String botReply = "Unga available balance ₹12,500.00";
        ChatMessage botMsg = new ChatMessage(botReply, false, now);

        assertEquals(botReply, botMsg.getMessage());
        assertFalse(botMsg.isUser());
        assertEquals(now, botMsg.getTimestamp());
    }
}
