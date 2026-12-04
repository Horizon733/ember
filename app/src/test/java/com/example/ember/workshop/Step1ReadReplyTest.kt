package com.example.ember.workshop

import com.example.ember.ai.JournalAgent.Companion.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Step 1: turn whatever the model says into JSON. Run: ./gradlew :app:testDemoDebugUnitTest --tests "*Step1*" */
class Step1ReadReplyTest {
    @Test fun plainJson() = assertEquals("hi", parseJson("""{"answer": "hi"}""")?.optString("answer"))
    @Test fun codeFence() = assertEquals("add_task", parseJson("```json\n{\"tool\": \"add_task\"}\n```")?.optString("tool"))
    @Test fun chatterAround() = assertEquals("ok", parseJson("""Sure! {"answer": "ok"} Hope that helps.""")?.optString("answer"))
    @Test fun nestedArgs() = assertEquals("Call Sam", parseJson("""{"tool": "add_reminder", "args": {"title": "Call Sam"}}""")?.optJSONObject("args")?.optString("title"))
    @Test fun noJson() = assertNull(parseJson("I think you should rest."))
    @Test fun brokenJson() = assertNull(parseJson("""{"answer": }"""))
    @Test fun closingBeforeOpening() = assertNull(parseJson("} oops {"))
}
