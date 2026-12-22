package com.queuesense.simulator;

import com.queuesense.domain.PlaceType;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.OptionalDouble;

/**
 * Hand-written traffic rules used ONLY to generate fake history in dev.
 * They are plausible guesses, not real statistics.
 * <p>
 * Returns the expected crowd score for one hour, on the OccupancyLevel scale
 * (0 = EMPTY ... 4 = PACKED), or empty when the place is closed.
 */
public final class TrafficPatterns {

    private TrafficPatterns() {
    }

    public static OptionalDouble expectedScore(PlaceType type, ZonedDateTime localTime) {
        DayOfWeek day = localTime.getDayOfWeek();
        int hour = localTime.getHour();
        boolean startOfMonth = localTime.getDayOfMonth() <= 5;

        Double score = switch (type) {
            case PHARMACY -> pharmacy(day, hour);
            case POST_OFFICE -> postOffice(day, hour, startOfMonth);
            case BANK -> bank(day, hour, startOfMonth);
            case UNIVERSITY_RESTAURANT -> universityRestaurant(day, hour);
            case ADMINISTRATION -> administration(day, hour);
            case OTHER -> other(day, hour);
        };
        return score == null ? OptionalDouble.empty() : OptionalDouble.of(clamp(score));
    }

    /** Mon-Sat 8h-20h, Sunday morning on duty. Busy in the morning and after work. */
    private static Double pharmacy(DayOfWeek day, int hour) {
        if (day == DayOfWeek.SUNDAY) {
            return hour >= 9 && hour < 13 ? 1.5 : null;
        }
        if (hour < 8 || hour >= 20) {
            return null;
        }
        double score = switch (hour) {
            case 9, 10 -> 2.8;
            case 11, 16, 19 -> 2.0;
            case 17, 18 -> 3.0;
            case 12, 13, 14 -> 1.0;
            default -> 1.3;
        };
        return day == DayOfWeek.SATURDAY ? score + 0.3 : score;
    }

    /** Mon-Fri 8h-17h, Saturday morning. Pensions and bills make the start of the month busier. */
    private static Double postOffice(DayOfWeek day, int hour, boolean startOfMonth) {
        double score;
        if (day == DayOfWeek.SUNDAY) {
            return null;
        } else if (day == DayOfWeek.SATURDAY) {
            if (hour < 8 || hour >= 12) {
                return null;
            }
            score = 2.0;
        } else {
            if (hour < 8 || hour >= 17) {
                return null;
            }
            score = switch (hour) {
                case 9, 10 -> 3.0;
                case 11 -> 2.5;
                case 14, 15 -> 2.3;
                case 12, 13 -> 1.5;
                default -> 1.5;
            };
        }
        return startOfMonth ? score + 0.8 : score;
    }

    /** Mon-Fri 8h-16h. Salaries arrive at the start of the month; Monday mornings are busier. */
    private static Double bank(DayOfWeek day, int hour, boolean startOfMonth) {
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY || hour < 8 || hour >= 16) {
            return null;
        }
        double score = switch (hour) {
            case 9, 10, 11 -> 2.5;
            case 13, 14 -> 1.8;
            default -> 1.2;
        };
        if (startOfMonth) {
            score += 1.3;
        }
        if (day == DayOfWeek.MONDAY && hour < 12) {
            score += 0.4;
        }
        return score;
    }

    /** Mon-Sat, lunch 11h-14h and dinner 18h-21h. Packed at noon. */
    private static Double universityRestaurant(DayOfWeek day, int hour) {
        if (day == DayOfWeek.SUNDAY) {
            return null;
        }
        Double score = switch (hour) {
            case 11 -> 1.8;
            case 12 -> 3.8;
            case 13 -> 2.8;
            case 18 -> 2.0;
            case 19 -> 3.0;
            case 20 -> 1.5;
            default -> null;
        };
        if (score == null) {
            return null;
        }
        return day == DayOfWeek.SATURDAY ? score - 1.0 : score;
    }

    /** Mon-Fri 8h-14h. Busy mid-morning, especially on Mondays. */
    private static Double administration(DayOfWeek day, int hour) {
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY || hour < 8 || hour >= 14) {
            return null;
        }
        double score = switch (hour) {
            case 9, 10 -> 3.2;
            case 11 -> 2.5;
            case 13 -> 1.0;
            default -> 1.5;
        };
        return day == DayOfWeek.MONDAY ? score + 0.5 : score;
    }

    /** Mon-Sat 9h-19h, small peaks at lunch and after work. */
    private static Double other(DayOfWeek day, int hour) {
        if (day == DayOfWeek.SUNDAY || hour < 9 || hour >= 19) {
            return null;
        }
        return switch (hour) {
            case 12 -> 2.2;
            case 17, 18 -> 2.5;
            default -> 1.0;
        };
    }

    private static double clamp(double score) {
        return Math.max(0.0, Math.min(4.0, score));
    }
}
