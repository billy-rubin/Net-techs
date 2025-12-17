package DNS.request;

public record RegisterDnsRequest(
        String domainName,
        String address
) implements DnsRequest {
}
