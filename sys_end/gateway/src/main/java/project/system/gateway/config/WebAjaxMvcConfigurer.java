package project.system.gateway.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.CollectionUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * @ProjectName: cloud-netflix
 * @Package: com.ruoyi.gateway.config
 * @ClassName: WebAjaxMvcConfigurer
 * @Author: zhangqiang
 * @Description:
 * @Date: 2023/6/3 00:33
 * @Version: 1.0
 */
@Configuration
public class WebAjaxMvcConfigurer {

        /**
         * 为了安全，建议只放行需要的地址(可以再yaml中定义进行映射方便扩展)
         */
        private List<String> sourceCors = Arrays.asList("http://localhost:5000");
        private List<String> methods = Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS");

        @Bean
        public CorsWebFilter corsWebFilter() {
            CorsConfiguration corsConfiguration = new CorsConfiguration();
            // 放行原始域
            if (CollectionUtils.isEmpty(sourceCors)) {
                corsConfiguration.addAllowedOriginPattern("*"); // 放行所有
            } else {
                for (String sourceCor : sourceCors) {
                    corsConfiguration.addAllowedOrigin(sourceCor);
                }
            }
            // 放行请求头
            if (CollectionUtils.isEmpty(methods)) {
                corsConfiguration.addAllowedHeader("*"); // 放行所有
            } else {
                for (String method : methods) {
                    corsConfiguration.addAllowedHeader(method);
                }
            }
            corsConfiguration.addAllowedOriginPattern("*");
            corsConfiguration.addAllowedMethod("*");
            corsConfiguration.addAllowedHeader("*");
            corsConfiguration.setAllowCredentials(true);

            UrlBasedCorsConfigurationSource urlBasedCorsConfigurationSource = new UrlBasedCorsConfigurationSource();

            urlBasedCorsConfigurationSource.registerCorsConfiguration("/**",corsConfiguration);
            return new CorsWebFilter(urlBasedCorsConfigurationSource);
        }



}
