/*
 * Copyright 2026 the ltsboot contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.kafka.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;

import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

/**
 * End-to-end {@link EmbeddedKafka} produce/consume round-trip regression test
 * verifying compatibility with Apache Kafka 3.9.x brokers.
 *
 * @author ltsboot contributors
 */
@EmbeddedKafka(partitions = 1, topics = EmbeddedKafkaRoundTripTests.TOPIC)
public class EmbeddedKafkaRoundTripTests {

	static final String TOPIC = "lts-embedded-roundtrip";

	@Test
	void produceAndConsumeRoundTrip(EmbeddedKafkaBroker embeddedKafka) throws Exception {
		Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafka);
		DefaultKafkaProducerFactory<String, String> producerFactory = new DefaultKafkaProducerFactory<>(
				producerProps, new StringSerializer(), new StringSerializer());
		Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
				"lts-embedded-roundtrip-group", "true", embeddedKafka);
		DefaultKafkaConsumerFactory<String, String> consumerFactory = new DefaultKafkaConsumerFactory<>(
				consumerProps, new StringDeserializer(), new StringDeserializer());
		try (Consumer<String, String> consumer = consumerFactory.createConsumer()) {
			embeddedKafka.consumeFromAnEmbeddedTopic(consumer, TOPIC);
			KafkaTemplate<String, String> template = new KafkaTemplate<>(producerFactory);
			SendResult<String, String> result = template.send(TOPIC, "lts-key", "lts-value")
					.get(10, TimeUnit.SECONDS);
			assertThat(result.getRecordMetadata().topic()).isEqualTo(TOPIC);
			ConsumerRecord<String, String> received = KafkaTestUtils.getSingleRecord(consumer, TOPIC);
			assertThat(received.key()).isEqualTo("lts-key");
			assertThat(received.value()).isEqualTo("lts-value");
		}
		finally {
			producerFactory.destroy();
		}
	}

}
