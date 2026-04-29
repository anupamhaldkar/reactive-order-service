package com.reactivestore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.reactive.TransactionalOperator;

@Configuration
public class TransactionConfig {

    @Bean
    public TransactionalOperator transactionalOperator(
            org.springframework.transaction.ReactiveTransactionManager transactionManager) {
        return TransactionalOperator.create(transactionManager);
    }
}
