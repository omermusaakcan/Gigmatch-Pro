// Represents an active connection between a customer and a freelancer.
public class Employment {
    private String customerId;
    private String freelancerId;
    private String serviceType;

    public Employment(String customerId, String freelancerId, String serviceType) {
        this.customerId = customerId;
        this.freelancerId = freelancerId;
        this.serviceType = serviceType;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getFreelancerId() {
        return freelancerId;
    }

    public String getServiceType() {
        return serviceType;
    }
}