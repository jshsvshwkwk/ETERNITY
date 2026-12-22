package com.eternity.app

// Pure state machine: the first corner survives sampling and failed saves.
internal class TradePickerState(initial: TradeField?, wizard: Boolean) {
    var isWizard = wizard
        private set
    var completed = false
        private set
    var field: TradeField? = if(wizard) TradeField.entries.first() else initial
        private set
    var anchor: Pair<Int,Int>? = null
        private set
    fun resetAnchor(){anchor=null}
    fun startWizard(){isWizard=true;completed=false;field=TradeField.entries.first();resetAnchor()}
    fun cycle(){
        if(isWizard&&!completed)return
        isWizard=false;completed=false
        val fields=listOf<TradeField?>(null)+TradeField.entries
        field=fields[(fields.indexOf(field)+1)%fields.size];resetAnchor()
    }
    fun previous(){field=TradeField.entries.getOrNull((field?.ordinal ?: TradeField.entries.size)-1)?:TradeField.entries.first();completed=false;resetAnchor()}
    fun next(){field=TradeField.entries.getOrNull((field?.ordinal ?: -1)+1)?:TradeField.entries.last();completed=false;resetAnchor()}
    fun select(x:Int,y:Int,color:Int):TradeSelection? {
        val current=field?:return null
        if(current.kind!=2)return TradeSelection(x,y,color=color)
        val a=anchor
        if(a==null){anchor=x to y;return null}
        return TradeSelection(minOf(a.first,x),minOf(a.second,y),maxOf(a.first,x)+1,maxOf(a.second,y)+1,color)
    }
    // Call only after commit succeeds and the persisted value is read back.
    fun advance():Boolean {
        resetAnchor()
        if(!isWizard)return false
        val current=field?:return false
        field=TradeField.entries.getOrNull(current.ordinal+1)
        completed=field==null
        return !completed
    }
}
