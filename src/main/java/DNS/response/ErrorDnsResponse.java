package DNS.response;

import DNS.DnsException;

public record ErrorDnsResponse(DnsException exception) implements DnsResponse {

    @Override
    public byte[] bytes() {
        return exception.getMessage().getBytes();
    }
}
