package ma.youcode.affiliatelink.shared.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// Toutes les métriques métier au même endroit.
// Les tags ont une liste de valeurs connue à l'avance : jamais d'identifiant
// (id de campagne, d'advertiser...), sinon une série par valeur et la mémoire explose.
@Component
@RequiredArgsConstructor
public class AffiliateMetrics {

    private final MeterRegistry registry;

    // clic enregistré, facturable ou non (doublon dans l'intervalle)
    public void click(boolean billable) {
        registry.counter("affiliate.clics", "facturable", String.valueOf(billable)).increment();
    }

    // à appeler au début de la déclaration pour mesurer sa durée
    public Timer.Sample startPostback() {
        return Timer.start(registry);
    }

    // resultat : accepte, doublon, refuse
    // raison : CLIC_INCONNU, AUTRE_MARQUE, FENETRE_DEPASSEE, TYPE_INCOMPATIBLE, BUDGET_EPUISE, AUCUNE
    public void postback(Timer.Sample sample, String resultat, String raison) {
        sample.stop(registry.timer("affiliate.postbacks", "resultat", resultat, "raison", raison));
    }

    // déclaration bloquée par la limite par minute (429)
    public void postbackLimited() {
        registry.counter("affiliate.postbacks.limites").increment();
    }

    // modele : CPC, CPL, CPA (CPA_FIXED et CPA_PERCENT sont regroupés)
    public void commission(String payoutModel) {
        String modele = payoutModel.startsWith("CPA") ? "CPA" : payoutModel;
        registry.counter("affiliate.commissions", "modele", modele).increment();
    }

    // decision : validee, refusee
    public void commissionDecision(String decision) {
        registry.counter("affiliate.commissions.decisions", "decision", decision).increment();
    }

    // cause : budget_epuise, advertiser_suspendu
    public void campaignsPaused(String cause, int count) {
        registry.counter("affiliate.campagnes.pauses", "cause", cause).increment(count);
    }
}