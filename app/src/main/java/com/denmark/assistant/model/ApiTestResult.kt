package com.denmark.assistant.model

sealed class ApiTestResult {
    data class Success(val message: String = "API Key Valid") : ApiTestResult()
    data class Error(val code: Int, val message: String) : ApiTestResult()
    data class NetworkError(val message: String) : ApiTestResult()
    object NotTested : ApiTestResult()
}