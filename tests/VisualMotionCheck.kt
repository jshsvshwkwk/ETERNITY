package com.eternity.app

fun main(){
    check(VisualMotion.opacity(0f)==.01f)
    check(VisualMotion.opacity(.01f)==.01f)
    check(VisualMotion.opacity(.1f)==.1f)
    check(VisualMotion.opacity(1f)==1f)
    check(VisualMotion.opacity(2f)==1f)
    check(VisualMotion.opacity(Float.NaN)==.92f)
    check(VisualMotion.opacity(Float.POSITIVE_INFINITY)==.92f)
    for(j in 0..10){
        val jitter=j/10f
        var previous=Float.MAX_VALUE
        for(i in 0..100){
            val gap=VisualMotion.lightningGap(i/100f,jitter)
            check(gap<=previous && gap>=.9f)
            previous=gap
        }
        check(previous in .89f..1.61f)
    }
    println("PASS: opacity bounds and 1111 monotonic lightning timing cases")
}
