package com.cateringplatform.account.application

import java.time.Duration

class LoginCodeRateLimitExceededException(val retryAfter: Duration) :
    RuntimeException("Too many login code requests")
