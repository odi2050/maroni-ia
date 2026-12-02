package me.rerere.ai.core

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** Local execution identity, never serialized into provider requests. */
class ToolInvocationContext(val invocationId: String, val messageId: String = "") :
    AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<ToolInvocationContext>
}
