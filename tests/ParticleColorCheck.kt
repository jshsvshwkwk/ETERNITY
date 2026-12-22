package com.eternity.app

fun main(){
    val colors=listOf(-1,0xff000000.toInt(),0xffff0000.toInt(),0xff00ff00.toInt(),0xff0000ff.toInt(),0xffaabbcc.toInt(),ParticleTint.FIREFLY,ParticleTint.LIGHTNING,ParticleTint.RAIN)
    for(c in colors){
        check(ParticleTint.parse(ParticleTint.hex(c))==c)
        check(ParticleTint.parse(ParticleTint.hex(c).lowercase().removePrefix("#"))==c)
        check(ParticleTint.alpha(c,0) ushr 24==0)
        check(ParticleTint.alpha(c,128) ushr 24==128)
        check(ParticleTint.alpha(c,128) and 0xffffff==c and 0xffffff)
        check(ParticleTint.mix(c,-1,0f)==c)
        check(ParticleTint.mix(c,-1,1f)==-1)
    }
    for(s in listOf("","#","#FF","#GG0000","#1234567","-12345","+12345","12 345"))check(ParticleTint.parse(s)==null)
    val original=WeatherTints(ParticleTint.FIREFLY,ParticleTint.LIGHTNING,ParticleTint.RAIN)
    check(original.fireflyCore==0xfffff5b0.toInt())
    check(original.glowColors.contentEquals(intArrayOf(0xfffff3a0.toInt(),0xaaddff6b.toInt(),0x33a9f75b,0x00a9f75b)))
    check(original.boltBody==0xffb7dcff.toInt()&&original.boltCore==0xffe6f4ff.toInt())
    check(original.rainDrop==0xffacd8ff.toInt()&&original.rainPuddle==0xff73b8e5.toInt())
    check(original.mistColors.contentEquals(intArrayOf(0x5086b7e2,0x2886b7e2,0x0086b7e2)))
    for(c in colors){
        val f=WeatherTints(c,original.lightning,original.rain)
        check(f.boltBody==original.boltBody&&f.rainDrop==original.rainDrop)
        if(c!=ParticleTint.FIREFLY){check(f.fireflyCore==c);check(f.glowColors.all{it and 0xffffff==c and 0xffffff})}
        val l=WeatherTints(original.firefly,c,original.rain)
        check(l.boltBody==c&&l.rainDrop==original.rainDrop&&l.glowColors.contentEquals(original.glowColors))
        val r=WeatherTints(original.firefly,original.lightning,c)
        check(r.rainDrop==c&&r.boltBody==original.boltBody&&r.glowColors.contentEquals(original.glowColors))
        if(c!=ParticleTint.RAIN)check(r.mistColors.all{it and 0xffffff==c and 0xffffff})
    }
    println("PASS: 9 RGB colors, HEX validation, opacity, independent effect colors, default palette compatibility and gradient tinting")
}
