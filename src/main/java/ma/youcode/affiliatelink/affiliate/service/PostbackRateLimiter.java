package ma.youcode.affiliatelink.affiliate.service;

import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import ma.youcode.affiliatelink.shared.exception.TooManyRequestsException;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

// Chaque advertiser a droit à N déclarations par minute (affiliate.postback-rate-limit-per-minute).
// Un compteur par advertiser : une marque qui dépasse ne bloque pas les autres.
@Slf4j
@Component
public class PostbackRateLimiter {

    private static final long ONE_MINUTE = 60_000;

    private final int limitPerMinute;
    private final AffiliateMetrics metrics;

    // advertiserId -> sa fenêtre en cours
    private final Map<Long, Window> windows = new HashMap<>();

    public PostbackRateLimiter(AffiliateProperties properties, AffiliateMetrics metrics) {
        this.limitPerMinute = properties.postbackRateLimitPerMinute();
        this.metrics = metrics;
    }

    // une fenêtre = l'heure de début + le nombre de déclarations depuis ce début
    private record Window(long start, int count) {
    }

    // synchronized : deux requêtes en même temps ne faussent pas le compteur
    public synchronized void check(Long advertiserId) {
        long now = System.currentTimeMillis();
        Window window = windows.get(advertiserId);

        // pas de fenêtre, ou fenêtre de plus d'une minute -> on recommence à zéro
        if (window == null || now - window.start() >= ONE_MINUTE) {
            window = new Window(now, 0);
        }

        window = new Window(window.start(), window.count() + 1);
        windows.put(advertiserId, window);

        if (window.count() > limitPerMinute) {
            // secondes restantes avant la fin de la fenêtre, arrondies au-dessus (entre 1 et 60)
            long millisLeft = ONE_MINUTE - (now - window.start());
            long secondsLeft = (millisLeft + 999) / 1000;
            log.warn("Postback rate limit reached for advertiser {} ({} per minute), retry in {} s",
                    advertiserId, limitPerMinute, secondsLeft);
            metrics.postbackLimited();
            throw new TooManyRequestsException("Too many postbacks, retry later", secondsLeft);
        }
    }
}