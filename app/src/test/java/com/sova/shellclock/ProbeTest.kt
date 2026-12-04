package com.sova.shellclock

import org.junit.Test

class ProbeTest {
    @Test
    fun probe() {
        println("PROBE normTrans=" + normalizeCommand("переведи на татарский привет"))
        println("PROBE normAsm=" + normalizeCommand("напиши код на ассемблере"))
        println("PROBE langAsm=" + detectCodeLanguage("напиши код на ассемблере"))
    }
}
