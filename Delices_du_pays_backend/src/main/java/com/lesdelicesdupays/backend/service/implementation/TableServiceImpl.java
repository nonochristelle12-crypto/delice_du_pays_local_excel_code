package com.lesdelicesdupays.backend.service.implementation;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.request.RestaurantTableRequest;
import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.DuplicateResourceException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.RestaurantTableMapper;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.OrderRepository;
import com.lesdelicesdupays.backend.repository.RestaurantTableRepository;
import com.lesdelicesdupays.backend.service.interfaces.TableService;

/**
 * Gestion des tables du restaurant et de leurs QR codes.
 */
@Service
public class TableServiceImpl implements TableService {

    private final RestaurantTableRepository tableRepository;
    private final OrderRepository orderRepository;
    private final ClientSessionRepository sessionRepository;
    private final String frontendBaseUrl;

    public TableServiceImpl(RestaurantTableRepository tableRepository,
                            OrderRepository orderRepository,
                            ClientSessionRepository sessionRepository,
                            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.tableRepository = tableRepository;
        this.orderRepository = orderRepository;
        this.sessionRepository = sessionRepository;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @Override
    public List<RestaurantTableResponse> listTables(boolean activeOnly) {
        return tableRepository.findAll(Sort.by("number")).stream() // triées par numéro
                .filter(table -> !activeOnly || table.isActive())
                .map(RestaurantTableMapper::toResponse)
                .toList();
    }

    @Override
    public RestaurantTableResponse getTable(UUID tableId) {
        return RestaurantTableMapper.toResponse(requireTable(tableId));
    }

    @Override
    public RestaurantTableResponse getTableByNumber(int number) {
        RestaurantTable table = tableRepository.findByNumber(number)
                .orElseThrow(() -> new ResourceNotFoundException("Table", number));
        return RestaurantTableMapper.toResponse(table);
    }

    @Override
    public RestaurantTableResponse createTable(RestaurantTableRequest request) {
        tableRepository.findByNumber(request.number()).ifPresent(existing -> {
            throw duplicateNumber(existing);
        });
        boolean active = request.active() == null || request.active(); // active par défaut
        return RestaurantTableMapper.toResponse(tableRepository.save(new RestaurantTable(request.number(), active)));
    }

    @Override
    public RestaurantTableResponse updateTable(UUID tableId, RestaurantTableRequest request) {
        RestaurantTable table = requireTable(tableId);
        if (table.getNumber() != request.number()) {
            tableRepository.findByNumber(request.number()).ifPresent(existing -> {
                throw duplicateNumber(existing);
            });
            table.setNumber(request.number());
            if (table.getQrCodeUrl() != null) {
                table.setQrCodeUrl(buildQrUrl(request.number())); // l'ancien QR code ne serait plus valable
            }
        }
        if (request.active() != null) {
            table.setActive(request.active()); // désactivation ou réactivation
        }
        return RestaurantTableMapper.toResponse(tableRepository.save(table));
    }

    @Override
    public void deleteTable(UUID tableId) {
        RestaurantTable table = requireTable(tableId);
        if (orderRepository.existsByTableId(tableId) || sessionRepository.existsByTableId(tableId)) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Cette table a déjà servi : désactivez-la plutôt que de la supprimer.");
        }
        tableRepository.delete(table);
    }

    @Override
    public RestaurantTableResponse generateQRCode(UUID tableId) {
        RestaurantTable table = requireTable(tableId);
        table.setQrCodeUrl(buildQrUrl(table.getNumber()));
        return RestaurantTableMapper.toResponse(tableRepository.save(table));
    }

    private RestaurantTable requireTable(UUID tableId) {
        return tableRepository.findById(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Table", tableId));
    }

    // Message précis si la table qui porte déjà ce numéro est désactivée
    private DuplicateResourceException duplicateNumber(RestaurantTable existing) {
        String message = existing.isActive()
                ? "La table n°" + existing.getNumber() + " existe déjà."
                : "La table n°" + existing.getNumber() + " existe déjà mais est désactivée : réactivez-la au lieu d'en créer une nouvelle.";
        return new DuplicateResourceException(message);
    }

    // Adresse du frontend + "/t/" + numéro, sans double barre oblique
    private String buildQrUrl(int number) {
        String base = frontendBaseUrl.endsWith("/")
                ? frontendBaseUrl.substring(0, frontendBaseUrl.length() - 1)
                : frontendBaseUrl;
        return base + "/t/" + number;
    }
}