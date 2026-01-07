import java.util.ArrayList;
import java.util.List;
import java.util.LinkedList;

// Singleton controller managing all users, services, and interactions.
public class GigMatchPlatform {

    // Interface for iterating over custom collections.
    interface ItemVisitor<T> {
        void visit(T item);
    }

    // Custom HashMap implementation using chaining with LinkedLists.
    static class MyHashMap<K, V> {
        static class Entry<K, V> {
            K key;
            V value;
            Entry(K key, V value) { this.key = key; this.value = value; }
        }
        private int capacity;
        private int size;
        private double loadFactor;
        LinkedList<Entry<K, V>>[] buckets;

        public MyHashMap() { this(16, 0.75); }
        public MyHashMap(int initialCapacity, double loadFactor) {
            this.capacity = initialCapacity;
            this.loadFactor = loadFactor;
            this.size = 0;
            this.buckets = new LinkedList[this.capacity];
            for (int i = 0; i < this.capacity; i++) buckets[i] = new LinkedList<>();
        }
        private int getBucketIndex(K key) { return (key == null) ? 0 : (key.hashCode() & 0x7FFFFFFF) % capacity; }

        public void put(K key, V value) {
            int index = getBucketIndex(key);
            for (Entry<K, V> entry : buckets[index]) {
                if (entry.key.equals(key)) { entry.value = value; return; }
            }
            buckets[index].add(new Entry<>(key, value));
            size++;
            if ((double) size / capacity >= loadFactor) resize();
        }
        public V get(K key) {
            int index = getBucketIndex(key);
            for (Entry<K, V> entry : buckets[index]) {
                if (entry.key.equals(key)) return entry.value;
            }
            return null;
        }
        public V remove(K key) {
            int index = getBucketIndex(key);
            Entry<K, V> toRemove = null;
            for (Entry<K, V> entry : buckets[index]) {
                if (entry.key.equals(key)) { toRemove = entry; break; }
            }
            if (toRemove != null) {
                buckets[index].remove(toRemove);
                size--;
                return toRemove.value;
            }
            return null;
        }
        public boolean containsKey(K key) { return get(key) != null; }
        public int size() { return this.size; }
        public void forEachValue(ItemVisitor<V> visitor) {
            for (LinkedList<Entry<K, V>> bucket : buckets) {
                for (Entry<K, V> entry : bucket) visitor.visit(entry.value);
            }
        }
        private void resize() {
            LinkedList<Entry<K, V>>[] oldBuckets = this.buckets;
            this.capacity *= 2;
            this.size = 0;
            this.buckets = new LinkedList[this.capacity];
            for (int i = 0; i < this.capacity; i++) buckets[i] = new LinkedList<>();
            for (LinkedList<Entry<K, V>> bucket : oldBuckets) {
                for (Entry<K, V> entry : bucket) put(entry.key, entry.value);
            }
        }
    }

    // Custom HashSet implementation wrapping MyHashMap.
    static class MyHashSet<T> {
        private MyHashMap<T, Object> map;
        private static final Object PRESENT = new Object();
        public MyHashSet() { map = new MyHashMap<>(); }
        public void add(T item) { map.put(item, PRESENT); }
        public void remove(T item) { map.remove(item); }
        public boolean contains(T item) { return map.containsKey(item); }
        public int size() { return map.size(); }
        public void forEach(ItemVisitor<T> visitor) {
            for (LinkedList<MyHashMap.Entry<T, Object>> bucket : map.buckets) {
                for (MyHashMap.Entry<T, Object> entry : bucket) visitor.visit(entry.key);
            }
        }
    }

    // Indexed Binary Max-Heap for efficient retrieval of top freelancers.
    static class IndexedHeap {
        private ArrayList<Freelancer> heap;
        private MyHashMap<String, Integer> indexMap;

        public IndexedHeap() {
            heap = new ArrayList<>();
            indexMap = new MyHashMap<>();
        }

        public void add(Freelancer f) {
            heap.add(f);
            int index = heap.size() - 1;
            indexMap.put(f.getId(), index);
            siftUp(index);
        }

        public void remove(Freelancer f) {
            Integer index = indexMap.get(f.getId());
            if (index == null) return;

            int lastIndex = heap.size() - 1;
            if (index == lastIndex) {
                heap.remove(lastIndex);
                indexMap.remove(f.getId());
            } else {
                swap(index, lastIndex);
                heap.remove(lastIndex);
                indexMap.remove(f.getId());
                siftUp(index);
                siftDown(index);
            }
        }

        // Updates position of freelancer if their score changed.
        public void update(Freelancer f) {
            Integer index = indexMap.get(f.getId());
            if (index != null) {
                siftUp(index);
                siftDown(index);
            }
        }

        public Freelancer poll() {
            if (heap.isEmpty()) return null;
            Freelancer top = heap.get(0);
            remove(top);
            return top;
        }

        public boolean isEmpty() { return heap.isEmpty(); }
        public int size() { return heap.size(); }

        private void siftUp(int k) {
            while (k > 0) {
                int p = (k - 1) / 2;
                if (isBetter(heap.get(k), heap.get(p))) {
                    swap(k, p);
                    k = p;
                } else {
                    break;
                }
            }
        }

        private void siftDown(int k) {
            int half = heap.size() / 2;
            while (k < half) {
                int child = 2 * k + 1;
                int right = child + 1;
                if (right < heap.size() && isBetter(heap.get(right), heap.get(child))) {
                    child = right;
                }
                if (isBetter(heap.get(child), heap.get(k))) {
                    swap(k, child);
                    k = child;
                } else {
                    break;
                }
            }
        }

        private void swap(int i, int j) {
            Freelancer fi = heap.get(i);
            Freelancer fj = heap.get(j);
            heap.set(i, fj);
            heap.set(j, fi);
            indexMap.put(fi.getId(), j);
            indexMap.put(fj.getId(), i);
        }

        private boolean isBetter(Freelancer a, Freelancer b) {
            int sa = a.getCachedCompositeScore();
            int sb = b.getCachedCompositeScore();
            if (sa != sb) return sa > sb;
            return a.getId().compareTo(b.getId()) < 0;
        }
    }

    private static GigMatchPlatform instance;

    private MyHashMap<String, Customer> customers;
    private MyHashMap<String, Freelancer> freelancers;

    // One max-heap per service type.
    private MyHashMap<String, IndexedHeap> serviceHeaps;

    private List<Freelancer> freelancersWithPendingChanges;
    private MyHashMap<String, ServiceType> serviceTypesMap;
    private List<ServiceType> serviceTypes;

    private GigMatchPlatform() {
        customers = new MyHashMap<>();
        freelancers = new MyHashMap<>();
        serviceHeaps = new MyHashMap<>();
        freelancersWithPendingChanges = new ArrayList<>();
        serviceTypes = new ArrayList<>();
        serviceTypesMap = new MyHashMap<>();
        initializeServiceTypes();
    }

    // Singleton accessor.
    public static GigMatchPlatform getInstance() {
        if (instance == null) instance = new GigMatchPlatform();
        return instance;
    }

    private void initializeServiceTypes() {
        addService(new ServiceType("paint", 70, 60, 50, 85, 90));
        addService(new ServiceType("web_dev", 95, 75, 85, 80, 90));
        addService(new ServiceType("graphic_design", 75, 85, 95, 70, 85));
        addService(new ServiceType("data_entry", 50, 50, 30, 95, 95));
        addService(new ServiceType("tutoring", 80, 95, 70, 90, 75));
        addService(new ServiceType("cleaning", 40, 60, 40, 90, 85));
        addService(new ServiceType("writing", 70, 85, 90, 80, 95));
        addService(new ServiceType("photography", 85, 80, 90, 75, 90));
        addService(new ServiceType("plumbing", 85, 65, 60, 90, 85));
        addService(new ServiceType("electrical", 90, 65, 70, 95, 95));
    }

    private void addService(ServiceType st) {
        serviceTypes.add(st);
        serviceTypesMap.put(st.name, st);
        serviceHeaps.put(st.name, new IndexedHeap());
    }

    private Customer findCustomer(String id) { return customers.get(id); }
    private Freelancer findFreelancer(String id) { return freelancers.get(id); }
    private ServiceType findServiceType(String name) { return serviceTypesMap.get(name); }
    private boolean isValidSkill(int skill) { return skill >= 0 && skill <= 100; }

    // Recalculates composite score and updates heap position.
    private void updateFreelancerScore(Freelancer f) {
        ServiceType service = findServiceType(f.getServiceType());
        if (service != null) {
            int score = calculateCompositeScore(f, service);
            f.setCachedCompositeScore(score);
            IndexedHeap heap = serviceHeaps.get(f.getServiceType());
            if (heap != null) heap.update(f);
        }
    }

    public String registerCustomer(String id) {
        if (customers.containsKey(id) || freelancers.containsKey(id)) {
            return "Some error occurred in register customer.";
        }
        Customer customer = new Customer(id);
        customers.put(id, customer);
        return "registered customer " + id;
    }

    public String registerFreelancer(String id, String serviceType, int price,
                                     int T, int C, int R, int E, int A) {
        if (customers.containsKey(id) || freelancers.containsKey(id) ||
                findServiceType(serviceType) == null ||
                price <= 0 || !isValidSkill(T) || !isValidSkill(C) ||
                !isValidSkill(R) || !isValidSkill(E) || !isValidSkill(A)) {
            return "Some error occurred in register freelancer.";
        }
        Freelancer freelancer = new Freelancer(id, serviceType, price, T, C, R, E, A);

        freelancers.put(id, freelancer);

        ServiceType service = findServiceType(serviceType);
        if (service != null) {
            int score = calculateCompositeScore(freelancer, service);
            freelancer.setCachedCompositeScore(score);
            serviceHeaps.get(serviceType).add(freelancer);
        }

        return "registered freelancer " + id;
    }

    public String employ(String customerId, String freelancerId) {
        Customer customer = findCustomer(customerId);
        Freelancer freelancer = findFreelancer(freelancerId);
        if (customer == null || freelancer == null || !freelancer.isAvailable() ||
                customer.isBlacklisted(freelancerId) || freelancer.isPlatformBlacklisted()) {
            return "Some error occurred in employ.";
        }
        Employment employment = new Employment(customerId, freelancerId, freelancer.getServiceType());
        customer.addEmployment(employment);
        freelancer.setCurrentEmployment(employment);
        return customerId + " employed " + freelancerId + " for " + freelancer.getServiceType();
    }

    // Retrieves top candidates from the heap.
    public String requestJob(String customerId, String serviceType, int numCandidates) {
        Customer customer = findCustomer(customerId);
        if (customer == null || findServiceType(serviceType) == null) {
            return "Some error occurred in request job.";
        }

        IndexedHeap heap = serviceHeaps.get(serviceType);
        if (heap == null || heap.isEmpty()) {
            return "no freelancers available";
        }

        ArrayList<Freelancer> validCandidates = new ArrayList<>();
        ArrayList<Freelancer> poppedBuffer = new ArrayList<>();

        // Pop top items until we find K valid ones.
        while (validCandidates.size() < numCandidates && !heap.isEmpty()) {
            Freelancer f = heap.poll();
            poppedBuffer.add(f);

            if (f.isAvailable() && !customer.isBlacklisted(f.getId())) {
                validCandidates.add(f);
            }
        }

        // Restore popped items to heap.
        for (Freelancer f : poppedBuffer) {
            heap.add(f);
        }

        if (validCandidates.isEmpty()) {
            return "no freelancers available";
        }

        StringBuilder output = new StringBuilder();
        output.append("available freelancers for ").append(serviceType)
                .append(" (top ").append(numCandidates).append("):");

        for (Freelancer f : validCandidates) {
            output.append("\n").append(f.getId()).append(" - composite: ")
                    .append(f.getCachedCompositeScore()).append(", price: ")
                    .append(f.getPrice()).append(", rating: ")
                    .append(String.format("%.1f", f.getAverageRating()));
        }

        // Auto-employ the best candidate.
        Freelancer best = validCandidates.get(0);
        Employment employment = new Employment(customerId, best.getId(), best.getServiceType());
        customer.addEmployment(employment);
        best.setCurrentEmployment(employment);

        output.append("\nauto-employed best freelancer: ").append(best.getId())
                .append(" for customer ").append(customerId);

        return output.toString();
    }

    public String cancelByCustomer(String customerId, String freelancerId) {
        Customer customer = findCustomer(customerId);
        Freelancer freelancer = findFreelancer(freelancerId);
        if (customer == null || freelancer == null) return "Some error occurred in cancel by customer.";

        Employment employment = freelancer.getCurrentEmployment();
        if (employment == null || !employment.getCustomerId().equals(customerId) || !employment.getFreelancerId().equals(freelancerId)) {
            return "Some error occurred in cancel by customer.";
        }

        customer.cancelEmployment(employment);
        freelancer.clearCurrentEmployment();
        customer.addCancellationPenalty();
        return "cancelled by customer: " + customerId + " cancelled " + freelancerId;
    }

    public String cancelByFreelancer(String freelancerId) {
        Freelancer freelancer = findFreelancer(freelancerId);
        if (freelancer == null) return "Some error occurred in cancel by freelancer.";

        Employment employment = freelancer.getCurrentEmployment();
        if (employment == null) return "Some error occurred in cancel by freelancer.";

        Customer customer = findCustomer(employment.getCustomerId());
        if (customer == null) return "Some error occurred in cancel by freelancer.";

        freelancer.cancelJob();
        freelancer.addRating(0); // Penalize with 0 rating
        freelancer.degradeSkills();
        freelancer.incrementMonthlyCancellations();

        updateFreelancerScore(freelancer);

        customer.removeEmployment(employment);
        freelancer.clearCurrentEmployment();

        StringBuilder output = new StringBuilder();
        output.append("cancelled by freelancer: ").append(freelancerId)
                .append(" cancelled ").append(customer.getId());

        // Ban logic for excessive cancellations.
        if (freelancer.getMonthlyCancellations() >= 5 && !freelancer.isPlatformBlacklisted()) {
            freelancer.setPlatformBlacklisted(true);
            output.append("\nplatform banned freelancer: ").append(freelancerId);
            IndexedHeap heap = serviceHeaps.get(freelancer.getServiceType());
            if (heap != null) heap.remove(freelancer);
        }

        return output.toString();
    }

    public String completeAndRate(String freelancerId, int rating) {
        Freelancer freelancer = findFreelancer(freelancerId);
        if (freelancer == null || rating < 0 || rating > 5) return "Some error occurred in complete and rate.";

        Employment employment = freelancer.getCurrentEmployment();
        if (employment == null) return "Some error occurred in complete and rate.";

        Customer customer = findCustomer(employment.getCustomerId());
        if (customer == null) return "Some error occurred in complete and rate.";

        int payment = customer.calculatePayment(freelancer.getPrice());
        customer.addSpending(payment);

        freelancer.addRating(rating);
        freelancer.completeJob();
        freelancer.incrementMonthlyCompletions();

        if (rating >= 4) applySkillGains(freelancer);

        updateFreelancerScore(freelancer);

        customer.removeEmployment(employment);
        freelancer.clearCurrentEmployment();

        return freelancerId + " completed job for " + customer.getId() + " with rating " + rating;
    }

    public String changeService(String freelancerId, String newService, int newPrice) {
        Freelancer freelancer = findFreelancer(freelancerId);
        if (freelancer == null || findServiceType(newService) == null || newPrice <= 0) {
            return "Some error occurred in change service.";
        }
        String oldService = freelancer.getServiceType();
        if (!freelancer.hasQueuedChange()) {
            freelancersWithPendingChanges.add(freelancer);
        }
        freelancer.queueServiceChange(newService, newPrice);
        return "service change for " + freelancerId + " queued from " + oldService + " to " + newService;
    }

    public String queryFreelancer(String freelancerId) {
        Freelancer freelancer = findFreelancer(freelancerId);
        if (freelancer == null) return "Some error occurred in query freelancer.";
        return freelancer.toString();
    }

    public String queryCustomer(String customerId) {
        Customer customer = findCustomer(customerId);
        if (customer == null) return "Some error occurred in query customer.";
        return customer.toString();
    }

    public String blacklist(String customerId, String freelancerId) {
        Customer customer = findCustomer(customerId);
        Freelancer freelancer = findFreelancer(freelancerId);
        if (customer == null || freelancer == null || customer.isBlacklisted(freelancerId)) {
            return "Some error occurred in blacklist.";
        }
        customer.addToBlacklist(freelancerId);
        return customerId + " blacklisted " + freelancerId;
    }

    public String unblacklist(String customerId, String freelancerId) {
        Customer customer = findCustomer(customerId);
        Freelancer freelancer = findFreelancer(freelancerId);
        if (customer == null || freelancer == null || !customer.isBlacklisted(freelancerId)) {
            return "Some error occurred in unblacklist.";
        }
        customer.removeFromBlacklist(freelancerId);
        return customerId + " unblacklisted " + freelancerId;
    }

    public String updateSkill(String freelancerId, int T, int C, int R, int E, int A) {
        Freelancer freelancer = findFreelancer(freelancerId);
        if (freelancer == null || !isValidSkill(T) || !isValidSkill(C) ||
                !isValidSkill(R) || !isValidSkill(E) || !isValidSkill(A)) {
            return "Some error occurred in update skill.";
        }
        freelancer.setSkills(T, C, R, E, A);

        updateFreelancerScore(freelancer);

        return "updated skills of " + freelancerId + " for " + freelancer.getServiceType();
    }

    public String simulateMonth() {
        // Update burnout status for all freelancers.
        freelancers.forEachValue(new ItemVisitor<Freelancer>() {
            @Override
            public void visit(Freelancer freelancer) {
                boolean burnoutChanged = false;
                if (freelancer.isBurnedOut()) {
                    if (freelancer.getMonthlyCompletions() <= 2) {
                        freelancer.setBurnedOut(false);
                        burnoutChanged = true;
                    }
                } else {
                    if (freelancer.getMonthlyCompletions() >= 5) {
                        freelancer.setBurnedOut(true);
                        burnoutChanged = true;
                    }
                }
                freelancer.resetMonthlyStats();

                if (burnoutChanged) {
                    updateFreelancerScore(freelancer);
                }
            }
        });

        // Update loyalty tiers for customers.
        customers.forEachValue(new ItemVisitor<Customer>() {
            @Override
            public void visit(Customer customer) {
                customer.updateStoredLoyaltyTier();
            }
        });

        // Apply queued service changes.
        for (Freelancer freelancer : freelancersWithPendingChanges) {
            String oldService = freelancer.getServiceType();
            freelancer.applyQueuedServiceChange();
            String newService = freelancer.getServiceType();

            if (!oldService.equals(newService)) {
                IndexedHeap oldHeap = serviceHeaps.get(oldService);
                if (oldHeap != null) oldHeap.remove(freelancer);

                if (!freelancer.isPlatformBlacklisted()) {
                    ServiceType st = findServiceType(newService);
                    if (st != null) {
                        int score = calculateCompositeScore(freelancer, st);
                        freelancer.setCachedCompositeScore(score);
                        IndexedHeap newHeap = serviceHeaps.get(newService);
                        if (newHeap != null) newHeap.add(freelancer);
                    }
                }
            } else {
                updateFreelancerScore(freelancer);
            }
        }
        freelancersWithPendingChanges.clear();
        return "month complete";
    }

    // Helper to calculate the composite score based on skills, rating, reliability, and burnout.
    private int calculateCompositeScore(Freelancer freelancer, ServiceType service) {
        double skillScore = calculateSkillScore(freelancer, service);
        double ratingScore = freelancer.getAverageRating() / 5.0;
        double reliabilityScore = calculateReliabilityScore(freelancer);
        double burnoutPenalty = freelancer.isBurnedOut() ? 0.45 : 0.0;

        double composite = 0.55 * skillScore + 0.25 * ratingScore + 0.20 * reliabilityScore - burnoutPenalty;
        return (int) Math.floor(10000 * composite);
    }

    // Helper to calculate dot product of freelancer skills vs service weights.
    private double calculateSkillScore(Freelancer freelancer, ServiceType service) {
        double dotProduct = freelancer.getT() * service.T +
                freelancer.getC() * service.C +
                freelancer.getR() * service.R +
                freelancer.getE() * service.E +
                freelancer.getA() * service.A;
        double serviceSum = service.T + service.C + service.R + service.E + service.A;
        if (serviceSum == 0) return 0.0;
        return dotProduct / (100.0 * serviceSum);
    }

    // Helper to calculate reliability (completions vs total).
    private double calculateReliabilityScore(Freelancer freelancer) {
        int total = freelancer.getCompletedJobs() + freelancer.getCancelledJobs();
        if (total == 0) return 1.0;
        return 1.0 - ((double) freelancer.getCancelledJobs() / total);
    }

    // Helper to increase skills for high ratings.
    private void applySkillGains(Freelancer freelancer) {
        ServiceType service = findServiceType(freelancer.getServiceType());
        if (service == null) return;

        // Sort skills to identify top 3 weighted skills for this service.
        int[] values = {service.T, service.C, service.R, service.E, service.A};
        Integer[] indices = {0, 1, 2, 3, 4};

        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4 - i; j++) {
                int idx1 = indices[j];
                int idx2 = indices[j + 1];
                boolean swap = false;
                if (values[idx2] > values[idx1]) swap = true;
                else if (values[idx2] == values[idx1]) {
                    if (idx2 < idx1) swap = true;
                }
                if (swap) {
                    indices[j] = idx2;
                    indices[j + 1] = idx1;
                }
            }
        }
        int primarySkillIndex = indices[0];
        int secondarySkill1Index = indices[1];
        int secondarySkill2Index = indices[2];

        int[] gains = new int[5];
        gains[primarySkillIndex] = 2;
        gains[secondarySkill1Index] = 1;
        gains[secondarySkill2Index] = 1;

        freelancer.applySkillGains(gains[0], gains[1], gains[2], gains[3], gains[4]);
    }
}