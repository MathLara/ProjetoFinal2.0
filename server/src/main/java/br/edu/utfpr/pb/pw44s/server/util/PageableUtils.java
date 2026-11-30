package br.edu.utfpr.pb.pw44s.server.util;

import br.edu.utfpr.pb.pw44s.server.error.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PageableUtils {

    private PageableUtils() {
    }

    public static Pageable restrictSort(Pageable pageable, Map<String, String> allowed, Sort defaultSort) {
        if (pageable.getSort().isUnsorted()) {
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), defaultSort);
        }
        List<Sort.Order> orders = new ArrayList<>();
        for (Sort.Order order : pageable.getSort()) {
            String property = allowed.get(order.getProperty());
            if (property == null) {
                throw new BadRequestException("Ordenação não permitida pelo campo '" + order.getProperty()
                        + "'. Campos válidos: " + String.join(", ", allowed.keySet()) + ".");
            }
            orders.add(new Sort.Order(order.getDirection(), property));
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }
}
