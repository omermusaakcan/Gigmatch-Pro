// Data class defining skill weights for a specific service category.
public class ServiceType {
    public final String name;
    public final int T, C, R, E, A;

    public ServiceType(String name, int T, int C, int R, int E, int A) {
        this.name = name;
        this.T = T;
        this.C = C;
        this.R = R;
        this.E = E;
        this.A = A;
    }
}