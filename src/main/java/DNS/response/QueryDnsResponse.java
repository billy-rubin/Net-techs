package DNS.response;

import DNS.DnsException;

public record QueryDnsResponse(String ip) implements DnsResponse {

    public QueryDnsResponse {
        if (ip == null) {
            throw new DnsException("address not found");
        }
    }

    @Override
    public byte[] bytes() {
        return ip.getBytes();
    }
}
