package com.example.ember

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        // "in.dishant.ember" (production) or "in.dishant.ember.demo" (demo)
        assertEquals(com.example.ember.BuildConfig.APPLICATION_ID, appContext.packageName)
        assertTrue(appContext.packageName.startsWith("in.dishant.ember"))
    }
}