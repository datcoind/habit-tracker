package com.example.base.firebase

sealed interface RemoteConfigState {
    data object Loading : RemoteConfigState
    data object Success : RemoteConfigState
    data class Error(val throwable: Throwable? = null) : RemoteConfigState
}