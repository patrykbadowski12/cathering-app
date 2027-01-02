package com.cateringplatform.account.application

import com.cateringplatform.account.domain.CustomerAccountId

class CustomerAccountNotFoundException(accountId: CustomerAccountId) :
    RuntimeException("Customer account ${accountId.value} not found")

class CustomerEmailAlreadyTakenException : RuntimeException("Customer account with this email already exists")

class CustomerAccountConcurrentlyModifiedException(accountId: CustomerAccountId) :
    RuntimeException("Customer account ${accountId.value} was modified concurrently")
