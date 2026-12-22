package io.hatchlane.http.domainrouting;

import java.lang.reflect.Proxy;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.ClassUtils;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@AutoConfiguration(
        beforeName = {
            "org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration",
            "org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration"
        })
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnClass(RequestMappingHandlerMapping.class)
public class DomainRoutingAutoConfiguration {
    @Bean
    static BeanDefinitionRegistryPostProcessor domainRoutingRegistrations(
            Environment environment, ObjectProvider<DynamicHostResolver> resolver) {
        return new BeanDefinitionRegistryPostProcessor() {
            @Override
            public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry)
                    throws BeansException {
                // Boot 4 moved this MVC extension point to a new package.
                String className =
                        ClassUtils.isPresent(
                                        "org.springframework.boot.webmvc.autoconfigure.WebMvcRegistrations",
                                        DomainRoutingAutoConfiguration.class.getClassLoader())
                                ? "org.springframework.boot.webmvc.autoconfigure.WebMvcRegistrations"
                                : "org.springframework.boot.autoconfigure.web.servlet.WebMvcRegistrations";
                Class<?> registrationsType;
                try {
                    registrationsType =
                            ClassUtils.forName(
                                    className,
                                    DomainRoutingAutoConfiguration.class.getClassLoader());
                } catch (ClassNotFoundException exception) {
                    throw new IllegalStateException(
                            "Spring Boot MVC registrations are unavailable", exception);
                }

                RootBeanDefinition definition = new RootBeanDefinition(registrationsType);
                definition.setInstanceSupplier(
                        () ->
                                Proxy.newProxyInstance(
                                        registrationsType.getClassLoader(),
                                        new Class<?>[] {registrationsType},
                                        (proxy, method, args) -> {
                                            if (method.getName()
                                                    .equals("getRequestMappingHandlerMapping")) {
                                                return new DomainRequestMappingHandlerMapping(
                                                        environment, resolver);
                                            }
                                            if (method.getName().equals("toString"))
                                                return "HatchlaneDomainWebMvcRegistrations";
                                            if (method.getName().equals("hashCode"))
                                                return System.identityHashCode(proxy);
                                            if (method.getName().equals("equals"))
                                                return proxy == args[0];
                                            return null;
                                        }));
                registry.registerBeanDefinition("hatchlaneDomainWebMvcRegistrations", definition);
            }

            @Override
            public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory)
                    throws BeansException {}
        };
    }

    @Bean
    DomainRoutingWebMvcConfigurer domainRoutingWebMvcConfigurer(
            Environment environment, ObjectProvider<DynamicHostResolver> resolver) {
        return new DomainRoutingWebMvcConfigurer(environment, resolver);
    }
}
