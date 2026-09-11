package uy.topcat.pd_backend.service;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Component;
import uy.topcat.pd_backend.dto.ReporteAgrupadoDto;
import uy.topcat.pd_backend.dto.ReporteFiltroDto;
import uy.topcat.pd_backend.dto.ReporteResponseDto;

/**
 * Renderiza un {@link ReporteResponseDto} a PDF (RF30) usando iText.
 */
@Component
public class ReportePdfExporter {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Font TITULO = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
    private static final Font SUBTITULO = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD);
    private static final Font NORMAL = new Font(Font.FontFamily.HELVETICA, 10);
    private static final Font CABECERA = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);
    private static final BaseColor COLOR_CABECERA = new BaseColor(63, 81, 181);

    public byte[] exportar(ReporteResponseDto reporte) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Document documento = new Document(PageSize.A4, 36, 36, 48, 36);
            PdfWriter.getInstance(documento, salida);
            documento.open();

            documento.add(new Paragraph("Reporte de seguimiento", TITULO));
            documento.add(parrafo("Generado: "
                    + (reporte.getGeneradoEn() == null ? "-" : reporte.getGeneradoEn().format(FECHA_HORA))));
            documento.add(parrafo(descripcionFiltro(reporte.getFiltro())));
            documento.add(new Paragraph(" "));

            documento.add(new Paragraph("Totales", SUBTITULO));
            documento.add(tablaTotales(reporte));
            documento.add(new Paragraph(" "));

            documento.add(new Paragraph("Desglose por carrera", SUBTITULO));
            documento.add(tablaDesglose(reporte.getPorCarrera(), "Carrera"));
            documento.add(new Paragraph(" "));

            documento.add(new Paragraph("Desglose por grupo", SUBTITULO));
            documento.add(tablaDesglose(reporte.getPorGrupo(), "Grupo"));

            documento.close();
            return salida.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF del reporte.", e);
        }
    }

    private String descripcionFiltro(ReporteFiltroDto f) {
        if (f == null) {
            return "Filtro: todos los datos";
        }
        StringBuilder sb = new StringBuilder("Filtro: ");
        sb.append("período ")
                .append(f.getDesde() == null ? "inicio" : f.getDesde().format(FECHA))
                .append(" a ")
                .append(f.getHasta() == null ? "hoy" : f.getHasta().format(FECHA));
        if (f.getIdCarrera() != null) {
            sb.append(" | carrera #").append(f.getIdCarrera());
        }
        if (f.getIdGrupo() != null) {
            sb.append(" | grupo #").append(f.getIdGrupo());
        }
        if (f.getIdEstudiante() != null) {
            sb.append(" | alumno #").append(f.getIdEstudiante());
        }
        return sb.toString();
    }

    private PdfPTable tablaTotales(ReporteResponseDto r) {
        PdfPTable tabla = new PdfPTable(2);
        tabla.setWidthPercentage(60);
        tabla.setHorizontalAlignment(Element.ALIGN_LEFT);
        celdaCabecera(tabla, "Métrica");
        celdaCabecera(tabla, "Total");
        fila(tabla, "Instancias", r.getTotalInstancias());
        fila(tabla, "Incidencias", r.getTotalIncidencias());
        fila(tabla, "Comunes", r.getTotalComunes());
        fila(tabla, "Recordatorios", r.getTotalRecordatorios());
        return tabla;
    }

    private PdfPTable tablaDesglose(List<ReporteAgrupadoDto> filas, String etiqueta) {
        PdfPTable tabla = new PdfPTable(new float[]{4, 2, 2, 2, 2});
        tabla.setWidthPercentage(100);
        celdaCabecera(tabla, etiqueta);
        celdaCabecera(tabla, "Instancias");
        celdaCabecera(tabla, "Incidencias");
        celdaCabecera(tabla, "Comunes");
        celdaCabecera(tabla, "Recordatorios");

        if (filas == null || filas.isEmpty()) {
            PdfPCell vacia = new PdfPCell(new Phrase("Sin datos para el filtro aplicado.", NORMAL));
            vacia.setColspan(5);
            vacia.setHorizontalAlignment(Element.ALIGN_CENTER);
            vacia.setPadding(6);
            tabla.addCell(vacia);
            return tabla;
        }

        for (ReporteAgrupadoDto f : filas) {
            celda(tabla, f.getNombre(), Element.ALIGN_LEFT);
            celda(tabla, String.valueOf(f.getTotalInstancias()), Element.ALIGN_CENTER);
            celda(tabla, String.valueOf(f.getTotalIncidencias()), Element.ALIGN_CENTER);
            celda(tabla, String.valueOf(f.getTotalComunes()), Element.ALIGN_CENTER);
            celda(tabla, String.valueOf(f.getTotalRecordatorios()), Element.ALIGN_CENTER);
        }
        return tabla;
    }

    private void fila(PdfPTable tabla, String metrica, long total) {
        celda(tabla, metrica, Element.ALIGN_LEFT);
        celda(tabla, String.valueOf(total), Element.ALIGN_CENTER);
    }

    private void celdaCabecera(PdfPTable tabla, String texto) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, CABECERA));
        celda.setBackgroundColor(COLOR_CABECERA);
        celda.setPadding(6);
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        tabla.addCell(celda);
    }

    private void celda(PdfPTable tabla, String texto, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto == null ? "" : texto, NORMAL));
        celda.setPadding(5);
        celda.setHorizontalAlignment(alineacion);
        tabla.addCell(celda);
    }

    private Paragraph parrafo(String texto) {
        return new Paragraph(texto, NORMAL);
    }
}
