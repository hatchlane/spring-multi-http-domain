package io.github.hatchlane.domainrouting;

import java.util.Map;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.env.Environment;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

final class DomainRoutingWebMvcConfigurer implements WebMvcConfigurer {
    static final String VARIABLES = DomainRoutingWebMvcConfigurer.class.getName() + ".variables";
    private final Environment environment;

    DomainRoutingWebMvcConfigurer(Environment environment) { this.environment = environment; }

    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (handler instanceof HandlerMethod method) {
                    DomainMapping annotation = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), DomainMapping.class);
                    if (annotation == null) annotation = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), DomainMapping.class);
                    if (annotation != null) {
                        String value = environment.resolveRequiredPlaceholders(annotation.value());
                        Map<String, String> variables = new DomainPattern(value).match(request.getServerName());
                        request.setAttribute(VARIABLES, variables);
                    }
                }
                return true;
            }
        });
    }

    @Override public void addArgumentResolvers(java.util.List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new HandlerMethodArgumentResolver() {
            @Override public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(DomainVariable.class) && parameter.getParameterType() == String.class;
            }

            @Override public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer container,
                    NativeWebRequest request, WebDataBinderFactory binderFactory) {
                DomainVariable annotation = parameter.getParameterAnnotation(DomainVariable.class);
                String name = annotation.value().isEmpty() ? parameter.getParameterName() : annotation.value();
                if (name == null) throw new IllegalArgumentException("@DomainVariable requires a name or Java -parameters compilation");
                @SuppressWarnings("unchecked")
                Map<String, String> variables = (Map<String, String>) request.getAttribute(VARIABLES, NativeWebRequest.SCOPE_REQUEST);
                if (variables == null || !variables.containsKey(name)) {
                    throw new IllegalArgumentException("No domain variable named '" + name + "' for " + parameter);
                }
                return variables.get(name);
            }
        });
    }
}
