package com.mmk.grpc;

import com.mmk.grpc.service.GreetingRequest;
import com.mmk.grpc.service.GreetingResponse;
import com.mmk.grpc.service.GreetingServiceGrpc;
import io.grpc.stub.StreamObserver;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.grpc.server.security.AuthenticationProcessInterceptor;
import org.springframework.grpc.server.security.GrpcSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Set;

@SpringBootApplication
public class GrpcServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrpcServiceApplication.class, args);
    }

    @Bean
    @GlobalServerInterceptor
    AuthenticationProcessInterceptor authenticationProcessInterceptor(GrpcSecurity grpcSecurity) throws Exception {
        return grpcSecurity.authorizeRequests(requestMapperConfigurer ->
                        requestMapperConfigurer
                                .methods("GreetingService.Greet").authenticated()
                                .methods("grpc.*/*").permitAll()
                                .allRequests().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .oauth2ResourceServer(c -> c.jwt(Customizer.withDefaults()))
                .build();
    }


    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    InMemoryUserDetailsManager inMemoryUserDetailsManager() {
        Set<UserDetails> users = Set.of(
                User.withUsername("sam")
                        .roles("USER")
                        .password(passwordEncoder().encode("pw"))
                        .build()
        );

        return new InMemoryUserDetailsManager(users);
    }

}

@Service
class DefaultGreetingService extends GreetingServiceGrpc.GreetingServiceImplBase {
    private final SecurityContextHolderStrategy contextHolderStrategy
            = SecurityContextHolder.getContextHolderStrategy();

    @Override
    public void greet(GreetingRequest request, StreamObserver<GreetingResponse> responseObserver) {
        Authentication authentication = contextHolderStrategy.getContext().getAuthentication();

        String name = Objects.requireNonNull(authentication).getName();
        String message = "Hello " + name;
        GreetingResponse greetingResponse = GreetingResponse.newBuilder().setMessage(message).build();

        responseObserver.onNext(greetingResponse);
        responseObserver.onCompleted();

        //super.greet(request, responseObserver);
    }
}