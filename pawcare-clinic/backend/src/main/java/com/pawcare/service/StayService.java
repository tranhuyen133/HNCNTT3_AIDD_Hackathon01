package com.pawcare.service;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.RescheduleRequest;
import com.pawcare.exception.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.Stay;
import com.pawcare.model.StayReschedule;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.StayRepository;
import com.pawcare.repository.StayRescheduleRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;

  private final StayRepository stayRepository;
  private final StayRescheduleRepository stayRescheduleRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      StayRescheduleRepository stayRescheduleRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
    this.stayRescheduleRepository = stayRescheduleRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Stay> listStays(String statusFilter, String petNameFilter) {
    List<Stay> stays = stayRepository.findAllByOrderByIdAsc();
    if (statusFilter != null && !statusFilter.isBlank()) {
      StayStatus targetStatus;
      try {
        targetStatus = StayStatus.valueOf(statusFilter.trim().toUpperCase());
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status: " + statusFilter);
      }
      stays = stays.stream().filter(stay -> stay.getStatus() == targetStatus).toList();
    }
    if (petNameFilter != null && !petNameFilter.isBlank()) {
      String query = petNameFilter.trim().toLowerCase();
      stays = stays.stream()
          .filter(stay -> stay.getPetName() != null && stay.getPetName().toLowerCase().contains(query))
          .toList();
    }
    return stays;
  }

  public Stay cancelStay(Long id) {
    Stay stay = stayRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found"));
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled");
    }
    stay.setStatus(StayStatus.CANCELLED);
    return stayRepository.save(stay);
  }

  public Map<String, Object> rescheduleStay(Long id, RescheduleRequest request) {
    Stay stay = stayRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found"));
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be rescheduled");
    }

    LocalDate today = getToday();
    LocalDate newCheckInDate = parseStrictDate(
        request != null ? request.getNewCheckInDate() : null, "newCheckInDate");
    if (newCheckInDate.equals(stay.getCheckInDate())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate must be different from current checkInDate");
    }
    if (newCheckInDate.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate cannot be before TODAY");
    }
    if (stay.getRescheduleCount() >= 2) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum reschedule limit (2) reached");
    }

    long noticeDays = ChronoUnit.DAYS.between(today, stay.getCheckInDate());
    if (noticeDays < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot reschedule past check-in date");
    }

    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        newCheckInDate, stay.getKennelType(), StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for the new date");
    }

    int fee;
    if (noticeDays >= 3) {
      fee = 0;
    } else if (noticeDays >= 1) {
      fee = (int) Math.round(stay.getTotalPrice() * 0.15);
    } else {
      fee = (int) Math.round(stay.getTotalPrice() * 0.30);
    }

    StayReschedule record = new StayReschedule();
    record.setStayId(stay.getId());
    record.setOldCheckInDate(stay.getCheckInDate());
    record.setNewCheckInDate(newCheckInDate);
    record.setNoticeDays((int) noticeDays);
    record.setFee(fee);
    record.setRescheduledDate(today);
    stayRescheduleRepository.save(record);

    stay.setCheckInDate(newCheckInDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay updated = stayRepository.save(stay);

    List<StayReschedule> history = stayRescheduleRepository.findByStayIdOrderByIdAsc(id);
    return Map.of("stay", updated, "fee", fee, "history", history);
  }

  public List<StayReschedule> getRescheduleHistory(Long id) {
    if (!stayRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Stay not found");
    }
    return stayRescheduleRepository.findByStayIdOrderByIdAsc(id);
  }

  public Stay completeStay(Long id, CompleteStayRequest request) {
    Stay stay = stayRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found"));
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be completed");
    }
    LocalDate today = getToday();
    if (stay.getCheckInDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot complete stay before check-in date");
    }

    String code = request != null && request.getLoyaltyCode() != null
        ? request.getLoyaltyCode().trim()
        : "";
    int discount = 0;
    if (!code.isEmpty()) {
      if ("PAW10".equals(code) && stay.getNights() >= 2) {
        discount = (int) Math.min(100000, Math.round(stay.getTotalPrice() * 0.10));
      } else {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Invalid loyaltyCode or stay does not qualify for PAW10");
      }
    }

    int finalAmount = stay.getTotalPrice() + stay.getTotalFee() - discount;
    stay.setDiscount(discount);
    stay.setFinalAmount(finalAmount);
    stay.setStatus(StayStatus.COMPLETED);
    stay.setCompletedDate(today);
    return stayRepository.save(stay);
  }

  public Map<String, Object> getDailyReport(String rawDate) {
    LocalDate date = parseStrictDate(rawDate, "date");
    List<Stay> allStays = stayRepository.findAllByOrderByIdAsc();

    long smallBooked = allStays.stream()
        .filter(s -> s.getStatus() == StayStatus.BOOKED
            && date.equals(s.getCheckInDate())
            && s.getKennelType() == KennelType.SMALL)
        .count();
    long largeBooked = allStays.stream()
        .filter(s -> s.getStatus() == StayStatus.BOOKED
            && date.equals(s.getCheckInDate())
            && s.getKennelType() == KennelType.LARGE)
        .count();

    List<Stay> completed = allStays.stream()
        .filter(s -> s.getStatus() == StayStatus.COMPLETED
            && date.equals(s.getCompletedDate()))
        .toList();

    int totalPrice = completed.stream().mapToInt(Stay::getTotalPrice).sum();
    int totalFee = completed.stream().mapToInt(Stay::getTotalFee).sum();
    int totalDiscount = completed.stream().mapToInt(Stay::getDiscount).sum();
    int totalFinalAmount = completed.stream().mapToInt(Stay::getFinalAmount).sum();

    return Map.of(
        "date", date.toString(),
        "capacity", Map.of(
            "SMALL", Map.of(
                "booked", smallBooked,
                "remaining", Math.max(0, MAX_CAPACITY_PER_TYPE - smallBooked),
                "max", MAX_CAPACITY_PER_TYPE),
            "LARGE", Map.of(
                "booked", largeBooked,
                "remaining", Math.max(0, MAX_CAPACITY_PER_TYPE - largeBooked),
                "max", MAX_CAPACITY_PER_TYPE)),
        "revenue", Map.of(
            "completedCount", completed.size(),
            "totalPrice", totalPrice,
            "totalFee", totalFee,
            "totalDiscount", totalDiscount,
            "totalFinalAmount", totalFinalAmount));
  }

  public Stay createStay(CreateStayRequest request) {
    if (request == null || request.getPetName() == null || request.getPetName().isBlank()
        || request.getOwnerName() == null || request.getOwnerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "petName and ownerName are required");
    }
    KennelType kennelType;
    try {
      kennelType = KennelType.valueOf(request.getKennelType());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book a date in the past");
    }
    if (request.getNights() == null || request.getNights() < 1 || request.getNights() > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "nights must be between 1 and 30");
    }
    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        checkInDate, kennelType, StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for this date");
    }

    Stay stay = new Stay();
    stay.setPetName(request.getPetName().trim());
    stay.setOwnerName(request.getOwnerName().trim());
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(request.getNights());
    stay.setTotalPrice(kennelType.getPricePerNight() * request.getNights());
    stay.setStatus(StayStatus.BOOKED);
    return stayRepository.save(stay);
  }
}
