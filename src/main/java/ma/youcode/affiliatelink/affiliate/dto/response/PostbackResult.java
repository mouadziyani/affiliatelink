package ma.youcode.affiliatelink.affiliate.dto.response;

public record PostbackResult(
        ConversionResDto conversion,
        boolean created) {
}