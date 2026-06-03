package com.export.dashboard.batch.config;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import feign.Logger;
import feign.Request;
import feign.Retryer;
import feign.codec.Decoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.boot.autoconfigure.http.HttpMessageConverters;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;

import java.util.concurrent.TimeUnit;

/**
 * Feign Client 설정 - apis.data.go.kr XML 응답 파싱
 */
@Configuration
@EnableFeignClients(basePackages = "com.export.dashboard.batch.service")
public class FeignClientConfiguration {

    @Value("${customs.api.connect-timeout:10000}")
    private int connectTimeout;

    @Value("${customs.api.read-timeout:30000}")
    private int readTimeout;

    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(
            connectTimeout, TimeUnit.MILLISECONDS,
            readTimeout, TimeUnit.MILLISECONDS,
            true
        );
    }

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

    @Bean
    public Retryer retryer() {
        return Retryer.NEVER_RETRY;
    }

    @Bean
    public Decoder feignDecoder() {
        MappingJackson2XmlHttpMessageConverter xmlConverter =
            new MappingJackson2XmlHttpMessageConverter(new XmlMapper());
        ObjectFactory<HttpMessageConverters> factory =
            () -> new HttpMessageConverters(xmlConverter);
        return new SpringDecoder(factory);
    }
}
