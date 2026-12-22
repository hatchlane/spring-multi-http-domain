package io.hatchlane.http.domainrouting;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.MethodParameter;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

final class DomainRoutingWebMvcConfigurer implements WebMvcConfigurer {
    static final String VARIABLES = DomainRoutingWebMvcConfigurer.class.getName() + ".variables";
    private final Environment environment;
    private final ObjectProvider<DynamicHostResolver> resolver;

    DomainRoutingWebMvcConfigurer(
            Environment environment, ObjectProvider<DynamicHostResolver> resolver) {
        this.environment = environment;
        this.resolver = resolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(
                new HandlerInterceptor() {
                    @Override
                    public boolean preHandle(
                            HttpServletRequest request,
                            HttpServletResponse response,
                            Object handler) {
                        if (handler instanceof HandlerMethod method) {
                            HostAnnotations.Rule rule =
                                    HostAnnotations.rule(method.getMethod(), method.getBeanType());
                            if (rule != null) {
                                Map<String, String> variables;
                                if (rule.dynamic()) {
                                    variables =
                                            DynamicHostSupport.resolve(
                                                            request, resolver.getObject())
                                                    .orElseThrow();
                                } else {
                                    String value =
                                            environment.resolveRequiredPlaceholders(rule.pattern());
                                    variables =
                                            new DomainPattern(value).match(request.getServerName());
                                }
                                request.setAttribute(VARIABLES, variables);
                            }
                        }
                        return true;
                    }
                });
    }

    @Override
    public void addArgumentResolvers(java.util.List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(
                new HandlerMethodArgumentResolver() {
                    @Override
                    public boolean supportsParameter(MethodParameter parameter) {
                        return parameter.getParameterType() == String.class
                                && (parameter.hasParameterAnnotation(HostVariable.class)
                                        || parameter.hasParameterAnnotation(DomainVariable.class));
                    }

                    @Override
                    public Object resolveArgument(
                            MethodParameter parameter,
                            ModelAndViewContainer container,
                            NativeWebRequest request,
                            WebDataBinderFactory binderFactory) {
                        HostVariable host = parameter.getParameterAnnotation(HostVariable.class);
                        DomainVariable domain =
                                parameter.getParameterAnnotation(DomainVariable.class);
                        if (host != null && domain != null) {
                            throw new IllegalArgumentException(
                                    "Use only one of @HostVariable or @DomainVariable on "
                                            + parameter);
                        }
                        String explicitName = host != null ? host.value() : domain.value();
                        String name =
                                explicitName.isEmpty()
                                        ? parameter.getParameterName()
                                        : explicitName;
                        if (name == null)
                            throw new IllegalArgumentException(
                                    "@HostVariable requires a name or Java -parameters compilation");
                        @SuppressWarnings("unchecked")
                        Map<String, String> variables =
                                (Map<String, String>)
                                        request.getAttribute(
                                                VARIABLES, NativeWebRequest.SCOPE_REQUEST);
                        if (variables == null || !variables.containsKey(name)) {
                            throw new IllegalArgumentException(
                                    "No host variable named '" + name + "' for " + parameter);
                        }
                        return variables.get(name);
                    }
                });
    }
}
