package com.mobility.subscription.config;

import java.time.Clock;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;

import com.mobility.events.Topics;

@Configuration
@EnableScheduling
class SubscriptionConfig {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** 애그리거트 저장, Outbox 기록, 처리한 이벤트 기록을 한 트랜잭션으로 묶는다 (레플리카셋 필요). */
    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory factory) {
        return new MongoTransactionManager(factory);
    }

    /** 처리 실패 시 1초 간격으로 3번 재시도하고, 그래도 실패하면 <토픽>-dlt 로 보낸다. */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(template), new FixedBackOff(1000L, 3));
    }

    @Bean
    NewTopic subscriptionEventsTopic() {
        return TopicBuilder.name(Topics.SUBSCRIPTION_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic paymentEventsTopic() {
        return TopicBuilder.name(Topics.PAYMENT_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic vehicleEventsTopic() {
        return TopicBuilder.name(Topics.VEHICLE_EVENTS).partitions(3).replicas(1).build();
    }
}
