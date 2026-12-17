package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.client.revision.PedidoRevisionClient;
import com.isil.edu.pe.spedidos.client.revision.PedidoSupervisionNoDisponibleException;
import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoRegistradaResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/supervision/pedidos")
public class PedidoSupervisionWebController {

    private static final int OBSERVACION_MAXIMA = 500;

    private final PedidoRevisionClient pedidoRevisionClient;

    public PedidoSupervisionWebController(PedidoRevisionClient pedidoRevisionClient) {
        this.pedidoRevisionClient = pedidoRevisionClient;
    }

    @GetMapping
    public String verSupervision(Model model, HttpServletResponse response) {
        try {
            model.addAttribute("revisiones", pedidoRevisionClient.listarRevisiones("TODOS"));
            model.addAttribute("resumen", pedidoRevisionClient.obtenerResumen());
            return "supervision-pedidos";
        } catch (PedidoSupervisionNoDisponibleException e) {
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            model.addAttribute("error", e.getMessage());
            return "error";
        }
    }

    @PostMapping("/{pedidoId}/revisar")
    public String registrarRevision(
            @PathVariable long pedidoId,
            @RequestParam(required = false) String observacion,
            RedirectAttributes redirectAttributes) {
        if (pedidoId <= 0 || observacion == null || observacion.isBlank()
                || observacion.trim().length() > OBSERVACION_MAXIMA) {
            redirectAttributes.addFlashAttribute(
                    "error", "Ingrese una observación de hasta 500 caracteres.");
            return "redirect:/supervision/pedidos";
        }

        try {
            RevisionPedidoRegistradaResponse revision = pedidoRevisionClient.registrarRevision(
                    pedidoId, observacion.trim());
            redirectAttributes.addFlashAttribute(
                    "exito", "Pedido #" + revision.pedidoId() + " revisado correctamente.");
        } catch (RestClientResponseException e) {
            redirectAttributes.addFlashAttribute("error", mensajeDeRespuesta(pedidoId, e));
        } catch (PedidoSupervisionNoDisponibleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/supervision/pedidos";
    }

    private String mensajeDeRespuesta(long pedidoId, RestClientResponseException e) {
        return switch (e.getStatusCode().value()) {
            case 400 -> "La observación enviada no es válida.";
            case 404 -> "El pedido #" + pedidoId + " no existe.";
            case 409 -> "El pedido #" + pedidoId + " ya fue revisado.";
            default -> "El servicio de pedidos respondió HTTP " + e.getStatusCode().value() + ".";
        };
    }
}
