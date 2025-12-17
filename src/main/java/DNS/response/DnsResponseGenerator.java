package DNS.response;

import DNS.DnsException;
import DNS.request.DiscoverDnsRequest;
import DNS.request.DnsRequest;
import DNS.request.QueryDnsRequest;
import DNS.request.RegisterDnsRequest;

import java.net.InetAddress;
import java.util.HashMap;

public class DnsResponseGenerator {

    private final InetAddress dnsServerAddress;
    private final HashMap<String, String> domainTable;

    public DnsResponseGenerator(
            InetAddress dnsServerAddress,
            HashMap<String, String> domainTable
    ) {
        this.dnsServerAddress = dnsServerAddress;
        this.domainTable = domainTable;
    }

    public DnsResponse getDnsResponse(DnsRequest request) {
        System.out.println("bipka");
        return switch (request) {
            case DiscoverDnsRequest ignore -> new DiscoverDnsResponse(dnsServerAddress);
            case QueryDnsRequest queryDnsRequest -> new QueryDnsResponse(domainTable.get(queryDnsRequest.domainName()));
            case RegisterDnsRequest registerDnsRequest -> {
                if (domainTable.containsKey(registerDnsRequest.domainName())) {
                    throw new DnsException("Duplicate domain name: " + registerDnsRequest.domainName());
                }
                domainTable.put(registerDnsRequest.domainName(), registerDnsRequest.address());
                yield new RegisterDnsResponse(registerDnsRequest.domainName(), registerDnsRequest.address());
            }
        };
    }
}
