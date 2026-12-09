package se.svent.tasting.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// creates the one claude client the whole app shares
@Configuration
public class AnthropicConfig {

    private static final Logger log = LoggerFactory.getLogger(AnthropicConfig.class);

    @Bean
    AnthropicClient anthropicClient(@Value("${app.ai.api-key}") String apiKey) {
        if (apiKey.isBlank()) {
            // tests and ci have no key, the app still starts but the guide is turned off
            log.warn("no ANTHROPIC_API_KEY found, the AI guide is turned off");
            return AnthropicOkHttpClient.builder().apiKey("not-set").build();
        }
        // only says that a key was found, never prints the key itself
        log.info("ANTHROPIC_API_KEY found, the AI guide is ready");
        return AnthropicOkHttpClient.builder().apiKey(apiKey).build();
    }
}