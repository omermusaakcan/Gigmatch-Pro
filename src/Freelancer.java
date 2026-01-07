// Represents a freelancer with skills, stats, and availability.
public class Freelancer implements Comparable<Freelancer> {
    private String id;
    private String serviceType;
    private int price;
    private int T, C, R, E, A; // Technical, Communication, Reliability, Experience, Adaptability

    private double averageRating;
    private int ratingCount;

    private int completedJobs;
    private int cancelledJobs;
    private boolean burnedOut;
    private boolean platformBlacklisted;
    private Employment currentEmployment;

    // Monthly stats for burnout logic.
    private int monthlyCompletions;
    private int monthlyCancellations;

    // Fields for handling delayed service changes.
    private String queuedServiceType;
    private int queuedPrice;
    private boolean hasQueuedChange;

    // Cached score for efficient heap sorting.
    private int cachedCompositeScore;

    public Freelancer(String id, String serviceType, int price, int T, int C, int R, int E, int A) {
        this.id = id;
        this.serviceType = serviceType;
        this.price = price;
        this.T = T;
        this.C = C;
        this.R = R;
        this.E = E;
        this.A = A;

        this.averageRating = 5.0;
        this.ratingCount = 1;

        this.completedJobs = 0;
        this.cancelledJobs = 0;
        this.burnedOut = false;
        this.platformBlacklisted = false;
        this.currentEmployment = null;
        this.monthlyCompletions = 0;
        this.monthlyCancellations = 0;
        this.hasQueuedChange = false;

        this.cachedCompositeScore = 0;
    }

    // Getters for core attributes.
    public String getId() { return id; }
    public String getServiceType() { return serviceType; }
    public int getPrice() { return price; }
    public int getT() { return T; }
    public int getC() { return C; }
    public int getR() { return R; }
    public int getE() { return E; }
    public int getA() { return A; }

    // Updates all skills at once.
    public void setSkills(int T, int C, int R, int E, int A) { this.T = T; this.C = C; this.R = R; this.E = E; this.A = A; }

    public double getAverageRating() { return averageRating; }

    // Updates rolling average rating.
    public void addRating(int rating) {
        this.averageRating = ((this.averageRating * this.ratingCount) + rating) / (this.ratingCount + 1);
        this.ratingCount++;
    }

    // Job statistics management.
    public int getCompletedJobs() { return completedJobs; }
    public int getCancelledJobs() { return cancelledJobs; }
    public void completeJob() { completedJobs++; }
    public void cancelJob() { cancelledJobs++; }

    // Status flags.
    public boolean isBurnedOut() { return burnedOut; }
    public void setBurnedOut(boolean burnedOut) { this.burnedOut = burnedOut; }
    public boolean isPlatformBlacklisted() { return platformBlacklisted; }
    public void setPlatformBlacklisted(boolean blacklisted) { this.platformBlacklisted = blacklisted; }

    // Checks availability (not employed and not banned).
    public boolean isAvailable() { return currentEmployment == null && !platformBlacklisted; }

    // Employment state.
    public Employment getCurrentEmployment() { return currentEmployment; }
    public void setCurrentEmployment(Employment employment) { this.currentEmployment = employment; }
    public void clearCurrentEmployment() { this.currentEmployment = null; }

    // Skill modification methods.
    public void applySkillGains(int gainT, int gainC, int gainR, int gainE, int gainA) {
        T = Math.min(100, T + gainT);
        C = Math.min(100, C + gainC);
        R = Math.min(100, R + gainR);
        E = Math.min(100, E + gainE);
        A = Math.min(100, A + gainA);
    }

    public void degradeSkills() {
        T = Math.max(0, T - 3);
        C = Math.max(0, C - 3);
        R = Math.max(0, R - 3);
        E = Math.max(0, E - 3);
        A = Math.max(0, A - 3);
    }

    // Monthly stat tracking.
    public int getMonthlyCompletions() { return monthlyCompletions; }
    public void incrementMonthlyCompletions() { monthlyCompletions++; }
    public int getMonthlyCancellations() { return monthlyCancellations; }
    public void incrementMonthlyCancellations() { monthlyCancellations++; }
    public void resetMonthlyStats() { monthlyCompletions = 0; monthlyCancellations = 0; }

    // Service change queue logic.
    public void queueServiceChange(String newServiceType, int newPrice) {
        this.queuedServiceType = newServiceType;
        this.queuedPrice = newPrice;
        this.hasQueuedChange = true;
    }
    public boolean hasQueuedChange() { return this.hasQueuedChange; }
    public void applyQueuedServiceChange() {
        if (hasQueuedChange) {
            this.serviceType = queuedServiceType;
            this.price = queuedPrice;
            this.hasQueuedChange = false;
        }
    }

    // Score caching for heap performance.
    public int getCachedCompositeScore() { return cachedCompositeScore; }
    public void setCachedCompositeScore(int score) { this.cachedCompositeScore = score; }

    // Comparison logic: Higher Score first, then ID asc.
    @Override
    public int compareTo(Freelancer other) {
        if (this.cachedCompositeScore != other.cachedCompositeScore) {
            return other.cachedCompositeScore - this.cachedCompositeScore;
        }
        return this.id.compareTo(other.id);
    }

    @Override
    public String toString() {
        return id + ": " + serviceType + ", price: " + price +
                ", rating: " + String.format("%.1f", getAverageRating()) +
                ", completed: " + completedJobs + ", cancelled: " + cancelledJobs +
                ", skills: (" + T + "," + C + "," + R + "," + E + "," + A + ")" +
                ", available: " + (isAvailable() ? "yes" : "no") +
                ", burnout: " + (burnedOut ? "yes" : "no");
    }
}