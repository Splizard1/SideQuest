package com.example.sidequest.community

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.sidequest.events.Event

class CommunityDetailsViewModel : ViewModel() {
    private val mutableEvent = MutableLiveData<Event>()
    val event: LiveData<Event> = mutableEvent
    private var snapshot: Event? = null
    private val watcher = CommunityQuestWatcher { snapshot?.let { mutableEvent.value = watcherEvent(it) } }
    private fun watcherEvent(event: Event): Event = watcher.resolve(event)
    fun bind(event: Event) {
        if (snapshot?.id == event.id) return
        snapshot = event; mutableEvent.value = event
    }
    fun start() { snapshot?.let { watcher.sync(listOf(it)); mutableEvent.value = watcher.resolve(it) } }
    fun stop() = watcher.stop()
    override fun onCleared() { stop(); super.onCleared() }
}
