// Helper wrapper for sorting logic (Composite Score desc, ID asc).
public class FreelancerRanking implements Comparable<FreelancerRanking> {
    public Freelancer freelancer;
    public int compositeScore;

    public FreelancerRanking(Freelancer freelancer, int compositeScore) {
        this.freelancer = freelancer;
        this.compositeScore = compositeScore;
    }

    @Override
    public int compareTo(FreelancerRanking other) {
        if (this.compositeScore != other.compositeScore) {
            return other.compositeScore - this.compositeScore;
        }
        return this.freelancer.getId().compareTo(other.freelancer.getId());
    }
}