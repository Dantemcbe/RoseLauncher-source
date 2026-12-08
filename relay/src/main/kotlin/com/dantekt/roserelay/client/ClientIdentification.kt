package com.dantekt.roserelay.client

object ClientIdentification {






    fun generateGUID(): Long {
        return kotlin.random.Random.nextLong()
    }
}