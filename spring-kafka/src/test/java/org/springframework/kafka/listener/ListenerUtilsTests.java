/*
 * Copyright 2021-2022 the original author or authors.
 * Modifications Copyright 2026 the ltsboot contributors.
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

package org.springframework.kafka.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.apache.commons.logging.LogFactory;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.core.log.LogAccessor;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.support.TopicPartitionOffset;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.SerializationUtils;

/**
 * @author Gary Russell
 * @author Francois Rosiere
 * @since 2.7.1
 *
 */
public class ListenerUtilsTests {

	@Test
	void stoppableSleep() throws InterruptedException {
		MessageListenerContainer container = mock(MessageListenerContainer.class);
		given(container.isRunning()).willReturn(true);
		long t1 = System.currentTimeMillis();
		ListenerUtils.stoppableSleep(container, 500);
		assertThat(System.currentTimeMillis() - t1).isGreaterThanOrEqualTo(500);
	}

	@Test
	void testCreationOfOffsetAndMetadataWithoutProvider() {
		final MessageListenerContainer container = mock(MessageListenerContainer.class);
		given(container.getContainerProperties()).willReturn(new ContainerProperties("foo"));
		final OffsetAndMetadata offsetAndMetadata = ListenerUtils.createOffsetAndMetadata(container, 1L);
		assertThat(offsetAndMetadata.offset()).isEqualTo(1);
		assertThat(offsetAndMetadata.metadata()).isEmpty();
	}

	@Test
	void testCreationOfOffsetAndMetadataWithProvider() {
		final MessageListenerContainer container = mock(MessageListenerContainer.class);
		final ContainerProperties properties = new ContainerProperties("foo");
		properties.setOffsetAndMetadataProvider((listenerMetadata, offset) -> new OffsetAndMetadata(offset, "my-metadata"));
		given(container.getContainerProperties()).willReturn(properties);
		final OffsetAndMetadata offsetAndMetadata = ListenerUtils.createOffsetAndMetadata(container, 1L);
		assertThat(offsetAndMetadata.offset()).isEqualTo(1);
		assertThat(offsetAndMetadata.metadata()).isEqualTo("my-metadata");
	}

	@SuppressWarnings("unchecked")
	@Test
	void foreignDeserializationExceptionHeaderIgnored() throws Exception {
		DeserializationCanaryException.DESERIALIZED.set(false);
		byte[] forgedPayload = serializedCanaryDeserializationException(false);
		RecordHeaders headers = new RecordHeaders(Collections.singletonList(
				new RecordHeader(SerializationUtils.VALUE_DESERIALIZER_EXCEPTION_HEADER, forgedPayload)));
		ConsumerRecord<String, String> rec = mock(ConsumerRecord.class);
		willReturn(headers).given(rec).headers();
		given(rec.topic()).willReturn("foo");
		given(rec.partition()).willReturn(1);
		given(rec.offset()).willReturn(0L);
		LogAccessor logger = spy(new LogAccessor(LogFactory.getLog(getClass())));
		ArgumentCaptor<Supplier<String>> captor = ArgumentCaptor.forClass(Supplier.class);
		willAnswer(inv -> null).given(logger).warn(captor.capture());

		assertThat(ListenerUtils.getExceptionFromHeader(rec,
				SerializationUtils.VALUE_DESERIALIZER_EXCEPTION_HEADER, logger)).isNull();
		assertThat(DeserializationCanaryException.DESERIALIZED.get()).isFalse();
		assertThat(captor.getValue().get())
				.isEqualTo("Foreign deserialization exception header in (foo-1@0) ignored; possible attack?");

		// Legitimate header produced by SerializationUtils must still be accepted
		Headers legitimateHeaders = new RecordHeaders();
		SerializationUtils.deserializationException(legitimateHeaders, "raw".getBytes(),
				new RuntimeException("boom"), false);
		willReturn(legitimateHeaders).given(rec).headers();
		DeserializationException valid = ListenerUtils.getExceptionFromHeader(rec,
				SerializationUtils.VALUE_DESERIALIZER_EXCEPTION_HEADER, logger);
		assertThat(valid).isNotNull();
		assertThat(valid.getData()).isEqualTo("raw".getBytes());
	}

	@SuppressWarnings("unchecked")
	@Test
	void checkDeserWhenNullIgnoresForeignHeadersWithoutErrorHandlingDeserializer() throws Exception {
		DeserializationCanaryException.DESERIALIZED.set(false);
		byte[] forgedValuePayload = serializedCanaryDeserializationException(false);
		byte[] forgedKeyPayload = serializedCanaryDeserializationException(true);

		TopicPartition tp = new TopicPartition("foo", 0);
		RecordHeaders valueHeaders = new RecordHeaders(Collections.singletonList(
				new RecordHeader(SerializationUtils.VALUE_DESERIALIZER_EXCEPTION_HEADER, forgedValuePayload)));
		ConsumerRecord<String, String> nullValueRec = new ConsumerRecord<>("foo", 0, 0L, 0L,
				TimestampType.CREATE_TIME, 0, 0, "k", null, valueHeaders, Optional.empty());
		RecordHeaders keyHeaders = new RecordHeaders(Collections.singletonList(
				new RecordHeader(SerializationUtils.KEY_DESERIALIZER_EXCEPTION_HEADER, forgedKeyPayload)));
		ConsumerRecord<String, String> nullKeyRec = new ConsumerRecord<>("foo", 0, 1L, 0L,
				TimestampType.CREATE_TIME, 0, 0, null, "v", keyHeaders, Optional.empty());

		Consumer<String, String> consumer = mock(Consumer.class);
		given(consumer.assignment()).willReturn(Collections.singleton(tp));
		AtomicBoolean polled = new AtomicBoolean();
		willAnswer(inv -> {
			if (polled.compareAndSet(false, true)) {
				return new ConsumerRecords<>(Collections.singletonMap(tp, Arrays.asList(nullValueRec, nullKeyRec)));
			}
			Thread.sleep(10);
			return ConsumerRecords.empty();
		}).given(consumer).poll(any(Duration.class));

		ConsumerFactory<String, String> cf = mock(ConsumerFactory.class);
		given(cf.createConsumer(any(), any(), any(), any())).willReturn(consumer);
		given(cf.getConfigurationProperties()).willReturn(Collections.emptyMap());

		CountDownLatch receivedLatch = new CountDownLatch(2);
		AtomicReference<Exception> errorRef = new AtomicReference<>();
		ContainerProperties props = new ContainerProperties(new TopicPartitionOffset("foo", 0));
		props.setCheckDeserExWhenKeyNull(true);
		props.setCheckDeserExWhenValueNull(true);
		props.setGroupId("cve-2023-34040-test");
		props.setMessageListener((MessageListener<String, String>) record -> receivedLatch.countDown());

		KafkaMessageListenerContainer<String, String> container = new KafkaMessageListenerContainer<>(cf, props);
		container.setCommonErrorHandler(new CommonErrorHandler() {

			@Override
			public void handleRecord(Exception thrownException, ConsumerRecord<?, ?> record,
					Consumer<?, ?> c, MessageListenerContainer listenerContainer) {
				errorRef.set(thrownException);
				receivedLatch.countDown();
			}

		});
		container.start();
		try {
			assertThat(receivedLatch.await(10, TimeUnit.SECONDS)).isTrue();
		}
		finally {
			container.stop();
		}
		assertThat(DeserializationCanaryException.DESERIALIZED.get()).isFalse();
		assertThat(errorRef.get()).isNull();
	}

	private static byte[] serializedCanaryDeserializationException(boolean isKey) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
			oos.writeObject(new DeserializationException("forged", new byte[] { 1 }, isKey,
					new DeserializationCanaryException()));
		}
		return baos.toByteArray();
	}

	private static final class DeserializationCanaryException extends RuntimeException {

		private static final long serialVersionUID = 1L;

		private static final AtomicBoolean DESERIALIZED = new AtomicBoolean();

		private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
			DESERIALIZED.set(true);
			in.defaultReadObject();
		}

	}

}

