package service;

import exceptions.InvalidPriorityException;
import model.PriorityLevel;
import model.RescueIncident;

// Works out the priority score and level of an incident
public class PriorityCalculator {

    // Score = condition points + danger points + animal points + location points (maximum 100)
    public int calculateScore(RescueIncident incident) {
        int score = 0;

        // 1. animal condition
        String condition = incident.getAnimal().getCondition();
        if (condition.equals("injured")) {
            score += 40;
        } else if (condition.equals("trapped")) {
            score += 35;
        } else if (condition.equals("abandoned")) {
            score += 20;
        } else {
            score += 15;
        }

        // 2. immediate danger
        if (incident.isImmediateDanger()) {
            score += 30;
        }

        // 3. number of animals (4 points each, up to 5 animals)
        int animals = incident.getNumberOfAnimals();
        if (animals > 5) {
            animals = 5;
        }
        score += animals * 4;

        // 4. location risk
        String risk = incident.getLocationRisk();
        if (risk.equals("HIGH")) {
            score += 10;
        } else if (risk.equals("MEDIUM")) {
            score += 5;
        }

        return score;
    }

    // Turn a score into a level
    public PriorityLevel classify(int score) {
        if (score < 0 || score > 100) {
            throw new InvalidPriorityException("Priority score must be between 0 and 100: " + score);
        }
        if (score >= 70) {
            return PriorityLevel.CRITICAL;
        } else if (score >= 50) {
            return PriorityLevel.HIGH;
        } else if (score >= 30) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }
}
