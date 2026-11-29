package org.example.lab1.interservice;

import java.time.Duration;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.example.lab1.interservice.grpc.GrpcSubscriptionAdapter;
import org.example.lab1.interservice.http.HttpSubscriptionAdapter;
import org.example.lab1.interservice.http.SubscriptionHttpClient;
import org.example.lab1.interservice.port.SubscriptionLookup;
import org.example.lab1.interservice.port.SubscriptionPriceLookup;
import org.example.lab1.interservice.port.SubscriptionStatusLookup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class InterserviceConfiguration {
    /** Створює декларативний HTTP-клієнт і застосовує тайм-аути з application.yml. */
    @Bean
    SubscriptionHttpClient subscriptionHttpClient(
            @Value("${interservice.http.base-url}") String baseUrl,
            @Value("${interservice.http.connect-timeout}") Duration connectTimeout,
            @Value("${interservice.http.read-timeout}") Duration readTimeout) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        var restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build().createClient(SubscriptionHttpClient.class);
    }

    /** Один канал повторно використовується всіма gRPC-викликами та закривається разом із Spring. */
    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel subscriptionChannel(@Value("${interservice.grpc.host}") String host,
                                       @Value("${interservice.grpc.port}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    /** Перевіряє налаштування на старті й вибирає рівно один адаптер для бізнес-портів. */
    @Bean
    HttpSubscriptionAdapter httpSubscriptionAdapter(SubscriptionHttpClient client) { return new HttpSubscriptionAdapter(client); }

    @Bean
    GrpcSubscriptionAdapter grpcSubscriptionAdapter(ManagedChannel channel,
            @Value("${interservice.grpc.deadline}") Duration deadline) {
        return new GrpcSubscriptionAdapter(channel, deadline);
    }

    @Bean
    SelectedSubscriptionAdapter selectedSubscriptionAdapter(
            @Value("${interservice.adapter:http}") String adapter,
            HttpSubscriptionAdapter http, GrpcSubscriptionAdapter grpc) {
        return switch (adapter.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "http" -> new SelectedSubscriptionAdapter(http);
            case "grpc" -> new SelectedSubscriptionAdapter(grpc);
            default -> throw new IllegalStateException("Unknown interservice.adapter '" + adapter + "'. Expected 'http' or 'grpc'.");
        };
    }

    /** Один вибраний адаптер надає всі три бізнес-операції сервісу A. */
    public record SelectedSubscriptionAdapter(SubscriptionLookup lookup, SubscriptionPriceLookup price,
                                               SubscriptionStatusLookup status) {
        SelectedSubscriptionAdapter(Object adapter) {
            this((SubscriptionLookup) adapter, (SubscriptionPriceLookup) adapter, (SubscriptionStatusLookup) adapter);
        }
    }
}
