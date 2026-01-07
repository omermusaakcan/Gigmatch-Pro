
// Represents a customer on the platform, tracking spending and loyalty.
public class Customer {
    private String id;
    private int totalSpent;
    private int cancellationPenalties;
    private String currentLoyaltyTier;

    // Custom set to store IDs of blacklisted freelancers.
    private GigMatchPlatform.MyHashSet<String> blacklistedFreelancers;

    // Custom map to store active employments (FreelancerID -> Employment).
    private GigMatchPlatform.MyHashMap<String, Employment> activeEmployments;
    private int totalEmploymentCount;

    public Customer(String id) {
        this.id = id;
        this.totalSpent = 0;
        this.cancellationPenalties = 0;
        this.currentLoyaltyTier = "BRONZE";

        this.blacklistedFreelancers = new GigMatchPlatform.MyHashSet<>();
        this.activeEmployments = new GigMatchPlatform.MyHashMap<>();
        this.totalEmploymentCount = 0;
    }

    public String getId() {
        return id;
    }

    // Updates total spending history.
    public void addSpending(int amount) {
        totalSpent += amount;
    }

    public int getTotalSpent() {
        return totalSpent;
    }

    // Increments penalty count for calculating effective spending.
    public void addCancellationPenalty() {
        cancellationPenalties++;
    }

    // Calculates spending adjusted for penalties ($250 per penalty).
    public int getEffectiveSpending() {
        return Math.max(0, totalSpent - (cancellationPenalties * 250));
    }

    // Determines loyalty tier based on effective spending.
    public String calculateRealTimeTier() {
        int effective = getEffectiveSpending();
        if (effective >= 5000) return "PLATINUM";
        if (effective >= 2000) return "GOLD";
        if (effective >= 500) return "SILVER";
        return "BRONZE";
    }

    // Caches the current tier to avoid recalculating constantly.
    public void updateStoredLoyaltyTier() {
        this.currentLoyaltyTier = calculateRealTimeTier();
    }

    // Calculates payment amount after applying tier-based discounts.
    public int calculatePayment(int freelancerPrice) {
        String tier = this.currentLoyaltyTier;
        double discount = 0.0;

        switch (tier) {
            case "SILVER": discount = 0.05; break;
            case "GOLD": discount = 0.10; break;
            case "PLATINUM": discount = 0.15; break;
        }
        return (int) Math.floor(freelancerPrice * (1.0 - discount));
    }

    // Blacklist management methods.
    public void addToBlacklist(String freelancerId) {
        blacklistedFreelancers.add(freelancerId);
    }

    public void removeFromBlacklist(String freelancerId) {
        blacklistedFreelancers.remove(freelancerId);
    }

    public boolean isBlacklisted(String freelancerId) {
        return blacklistedFreelancers.contains(freelancerId);
    }

    // Employment management methods.
    public void addEmployment(Employment employment) {
        activeEmployments.put(employment.getFreelancerId(), employment);
        totalEmploymentCount++;
    }

    public void removeEmployment(Employment employment) {
        activeEmployments.remove(employment.getFreelancerId());
    }

    public void cancelEmployment(Employment employment) {
        activeEmployments.remove(employment.getFreelancerId());
    }

    @Override
    public String toString() {
        return id + ": total spent: $" + totalSpent +
                ", loyalty tier: " + this.currentLoyaltyTier +
                ", blacklisted freelancer count: " + blacklistedFreelancers.size() +
                ", total employment count: " + totalEmploymentCount;
    }
}