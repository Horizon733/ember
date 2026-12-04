package com.example.ember.workshop

import com.example.ember.ai.JournalAgent.Companion.checkClaims
import org.junit.Assert.assertEquals
import org.junit.Test

/** Step 4: the model may only claim what a tool really did. Run: ./gradlew :app:testDemoDebugUnitTest --tests "*Step4*" */
class Step4CheckClaimsTest {
    private val noChange = "I didn't change anything — I can only add tasks and reminders."

    @Test fun honestAnswerPassesThrough() =
        assertEquals("You felt calmer this week.", checkClaims("You felt calmer this week.", emptyList()))
    @Test fun trueClaimPassesThrough() =
        assertEquals("Done — I'll remind you.", checkClaims("Done — I'll remind you.", listOf("Reminder set: Call Sam at 2026-12-05 09:00")))
    @Test fun falseClaimShowsToolError() =
        assertEquals("Error: that time is in the past.", checkClaims("I've set your reminder!", listOf("Error: that time is in the past.")))
    @Test fun falseClaimWithNoToolCall() =
        assertEquals(noChange, checkClaims("I've added it to your tasks.", emptyList()))
    @Test fun updateClaimIsNeverTrue() =
        assertEquals(noChange, checkClaims("I've moved your meeting to 5pm.", emptyList()))
    @Test fun updateClaimShowsWhatReallyHappened() =
        assertEquals("Saved task: Buy milk", checkClaims("I've updated your list.", listOf("Saved task: Buy milk")))
    @Test fun summaryAboutTheUserIsFine() =
        assertEquals("You set goals for the week.", checkClaims("You set goals for the week.", emptyList()))
}
