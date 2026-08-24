package com.stepcare.common.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Armazenamento local em disco (decisão do MVP). Guarda cada arquivo com nome gerado (não o nome
 * original) em uma subpasta por domínio (ex.: "doses", "ocorrencias") e devolve o caminho relativo
 * que a entidade grava em `foto_url`. Trocar a implementação por um client S3-compatible é a única
 * mudança necessária quando o projeto crescer além do MVP.
 */
@Service
public class FileStorageService {

    private final Path rootDir;

    public FileStorageService(@Value("${stepcare.storage.upload-dir}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível criar o diretório de upload: " + rootDir, e);
        }
    }

    public String store(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Arquivo de foto não pode ser vazio");
        }

        String extensao = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String nomeArquivo = UUID.randomUUID() + (StringUtils.hasText(extensao) ? "." + extensao : "");
        String caminhoRelativo = subDir + "/" + nomeArquivo;

        Path destino = rootDir.resolve(caminhoRelativo).normalize();
        if (!destino.startsWith(rootDir)) {
            throw new IllegalArgumentException("Caminho de destino inválido");
        }

        try {
            Files.createDirectories(destino.getParent());
            file.transferTo(destino);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao salvar arquivo: " + nomeArquivo, e);
        }

        return caminhoRelativo;
    }

    /**
     * Carrega o arquivo pelo caminho relativo salvo em `foto_url`. Não faz nenhuma checagem de
     * autorização — quem chama este método (ex.: DoseRegistroController) deve garantir antes que o
     * usuário autenticado tem acesso ao paciente dono do registro.
     */
    public Resource loadAsResource(String caminhoRelativo) {
        try {
            Path arquivo = rootDir.resolve(caminhoRelativo).normalize();
            if (!arquivo.startsWith(rootDir)) {
                throw new IllegalArgumentException("Caminho de arquivo inválido");
            }
            Resource resource = new UrlResource(arquivo.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalStateException("Arquivo não encontrado: " + caminhoRelativo);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Arquivo não encontrado: " + caminhoRelativo, e);
        }
    }
}
