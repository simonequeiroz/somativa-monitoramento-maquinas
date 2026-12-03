package br.com.cloudtech.monitoramento.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cloudtech.monitoramento.models.Maquina;
import br.com.cloudtech.monitoramento.models.Producao;

/**
 * Registro e consulta de dados de produção e consumo (RF02 e RF04),
 * incluindo um histórico básico consolidado por máquina.
 */
@RestController
@RequestMapping("/producao")
public class ProducaoController {

    private final Map<Long, Producao> registros = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    private final MaquinaController maquinaController;

    public ProducaoController(MaquinaController maquinaController) {
        this.maquinaController = maquinaController;
        salvar(new Producao(null, 1L, 12.5, "08:30", 150));
        salvar(new Producao(null, 1L, 10.0, "13:00", 120));
        salvar(new Producao(null, 2L, 7.8, "09:15", 80));
    }

    private Producao salvar(Producao producao) {
        producao.setId(sequencia.incrementAndGet());
        registros.put(producao.getId(), producao);
        return producao;
    }

    /** RF04 - Consultar dados de produção. */
    @GetMapping
    public List<Producao> listar() {
        List<Producao> lista = new ArrayList<>(registros.values());
        lista.sort(Comparator.comparing(Producao::getId));
        return lista;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPorId(@PathVariable Long id) {
        Producao producao = registros.get(id);
        if (producao == null) {
            return naoEncontrado(id);
        }
        return ResponseEntity.ok(producao);
    }

    @GetMapping("/maquina/{maquinaId}")
    public ResponseEntity<?> listarPorMaquina(@PathVariable Long maquinaId) {
        if (!maquinaController.existe(maquinaId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("erro", "Máquina com id " + maquinaId + " não encontrada"));
        }
        return ResponseEntity.ok(listar().stream().filter(p -> p.getMaquinaId().equals(maquinaId)).toList());
    }

    /** Histórico básico de produção e consumo, consolidado por máquina. */
    @GetMapping("/historico")
    public List<Map<String, Object>> historico() {
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (Maquina maquina : maquinaController.listar()) {
            List<Producao> daMaquina = listar().stream()
                    .filter(p -> p.getMaquinaId().equals(maquina.getId())).toList();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("maquinaId", maquina.getId());
            item.put("nome", maquina.getNome());
            item.put("status", maquina.getStatus());
            item.put("totalRegistros", daMaquina.size());
            item.put("consumoTotalKw", daMaquina.stream().mapToDouble(Producao::getConsumoKw).sum());
            item.put("totalPecasProduzidas", daMaquina.stream().mapToInt(Producao::getPecasProduzidas).sum());
            resultado.add(item);
        }
        return resultado;
    }

    /** RF02 - Registrar dados de produção. */
    @PostMapping
    public ResponseEntity<?> registrar(@RequestBody Producao producao) {
        String erro = validar(producao);
        if (erro != null) {
            return ResponseEntity.badRequest().body(Map.of("erro", erro));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(salvar(producao));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(@PathVariable Long id, @RequestBody Producao dados) {
        Producao producao = registros.get(id);
        if (producao == null) {
            return naoEncontrado(id);
        }
        String erro = validar(dados);
        if (erro != null) {
            return ResponseEntity.badRequest().body(Map.of("erro", erro));
        }
        producao.setMaquinaId(dados.getMaquinaId());
        producao.setConsumoKw(dados.getConsumoKw());
        producao.setHorarioAcionamento(dados.getHorarioAcionamento());
        producao.setPecasProduzidas(dados.getPecasProduzidas());
        return ResponseEntity.ok(producao);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> excluir(@PathVariable Long id) {
        if (registros.remove(id) == null) {
            return naoEncontrado(id);
        }
        return ResponseEntity.noContent().build();
    }

    private String validar(Producao p) {
        if (p == null || p.getMaquinaId() == null || p.getConsumoKw() == null
                || p.getHorarioAcionamento() == null || p.getHorarioAcionamento().isBlank()
                || p.getPecasProduzidas() == null) {
            return "Os campos maquinaId, consumoKw, horarioAcionamento e pecasProduzidas são obrigatórios";
        }
        if (!maquinaController.existe(p.getMaquinaId())) {
            return "Máquina com id " + p.getMaquinaId() + " não cadastrada";
        }
        if (p.getConsumoKw() < 0 || p.getPecasProduzidas() < 0) {
            return "consumoKw e pecasProduzidas não podem ser negativos";
        }
        return null;
    }

    private ResponseEntity<Map<String, String>> naoEncontrado(Long id) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("erro", "Registro de produção com id " + id + " não encontrado"));
    }
}
