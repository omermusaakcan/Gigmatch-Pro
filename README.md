# GigMatch Pro - Freelancing Platform Simulation

## Overview
GigMatch Pro is a scalable backend simulation for a gig economy platform similar to Upwork or Armut. The system matches Customers with Freelancers based on a sophisticated ranking engine.

This project demonstrates strong **Object-Oriented Design (OOD)** principles, handling user lifecycles, real-time job matching, and time-based simulations (monthly updates) for thousands of concurrent users.

## Key Features
* **Smart Matching Engine (Composite Scoring):** Implements a weighted ranking algorithm to find the best freelancer for a job. The score considers Skill Match (55%), Rating (25%), and Reliability (20%), while applying penalties for burnout.
* **Dynamic Skill Evolution:** Freelancer skills (Technical, Communication, Creativity, Efficiency, Attention) evolve dynamically. Successful jobs boost specific skills, while cancellations degrade them.
* **Burnout & Reliability System:** Simulates real-world constraints by tracking freelancer burnout (excessive work) and enforcing platform bans for frequent cancellations.
* **Time-Step Simulation:** Includes a `simulate_month` command that processes bulk updates, such as customer loyalty tier upgrades (Bronze to Platinum) and queued service changes.

## Technical Details
* **Language:** Java
* **Architecture:** Object-Oriented Programming (OOP) with distinct classes for `Customer`, `Freelancer`, and `Job` management.
* **Optimization:** Designed to handle large-scale test cases (up to 500,000 users) within strict time limits.

## How to Run
Ensure all source files are in the `src` directory.

```bash
# Compile
javac src/*.java

# Run
java src.Main inputs/large_test_case.txt outputs/output.txt