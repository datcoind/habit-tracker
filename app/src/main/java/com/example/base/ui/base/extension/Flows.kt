package com.example.base.ui.base.extension

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.resume

fun <T> Fragment.collectNotNull(
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    viewLifecycleOwner.collectNotNullInternal(flow, action)
}

fun <T> FragmentActivity.collectNotNull(
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    collectNotNullInternal(flow, action)
}

fun <T> collectNotNull(
    lifecycleOwner: LifecycleOwner?,
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    lifecycleOwner?.collectNotNullInternal(flow, action)
}

private fun <T> LifecycleOwner.collectNotNullInternal(
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect {
                it ?: return@collect
                action.invoke(it)
            }
        }
    }
}

fun <T> Fragment.collectOne(
    flow: MutableStateFlow<T?>,
    action: (T) -> Unit,
) {
    viewLifecycleOwner.collectOneInternal(flow, action)
}

fun <T> FragmentActivity.collectOne(
    flow: MutableStateFlow<T?>,
    action: (T) -> Unit,
) {
    collectOneInternal(flow, action)
}

fun <T> collectOne(
    lifecycleOwner: LifecycleOwner?,
    flow: MutableStateFlow<T?>,
    action: (T) -> Unit,
) {
    lifecycleOwner?.collectOneInternal(flow, action)
}

private fun <T> LifecycleOwner.collectOneInternal(
    flow: MutableStateFlow<T?>,
    action: (T) -> Unit,
) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect {
                it ?: return@collect
                action.invoke(it)
            }
        }
    }
}

fun <T> Fragment.collect(
    flow: Flow<T>,
    action: (T) -> Unit = {},
) {
    viewLifecycleOwner.collectInternal(flow, action)
}

fun <T> Fragment.collectNull(flow: Flow<T?>, action: (T?) -> Unit) {
    viewLifecycleOwner.collectNull(flow, action)
}

fun <T> FragmentActivity.collect(
    flow: Flow<T>,
    action: (T) -> Unit = {},
) {
    collectInternal(flow, action)
}

fun <T> collect(
    lifecycleOwner: LifecycleOwner?,
    flow: Flow<T>,
    action: (T) -> Unit,
) {
    lifecycleOwner?.collectInternal(flow, action)
}

private fun <T> LifecycleOwner.collectInternal(
    flow: Flow<T>,
    action: (T) -> Unit,
) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect {
                it ?: return@collect
                action.invoke(it)
            }
        }
    }
}


fun <T> Fragment.collectNotNullOnResume(
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    viewLifecycleOwner.collectNotNullOnResumeInternal(flow, action)
}

fun <T> FragmentActivity.collectNotNullOnResume(
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    collectNotNullOnResumeInternal(flow, action)
}


private fun <T> LifecycleOwner.collectNotNullOnResumeInternal(
    flow: Flow<T?>,
    action: (T) -> Unit,
) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.RESUMED) {
            flow.collect {
                it ?: return@collect
                action.invoke(it)
            }
        }
    }
}


private fun <T> LifecycleOwner.collectNull(flow: Flow<T?>, action: (T?) -> Unit) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect {
                action.invoke(it)
            }
        }
    }
}

fun <T> CancellableContinuation<T>.safeResume(value: T) {
    if (this.isActive)
        this.resume(value)
}

fun AppCompatActivity.launchWhenResumed(block: CoroutineScope.() -> Unit) {
    lifecycleScope.launch {
        lifecycle.withResumed {
            block()
        }
    }
}