import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "./SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "./SfarUi";

function PdfViewerModal({
  open,
  title = "Nota Fiscal (PDF)",
  fileName = "nota-fiscal.pdf",
  loadPdfBlob,
  onClose,
}) {
  const [blobUrl, setBlobUrl] = useState(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");

  useEffect(() => {
    if (!open || !loadPdfBlob) {
      return undefined;
    }

    let active = true;
    let currentUrl = null;

    async function fetchPdf() {
      setLoading(true);
      setErrorMessage("");
      try {
        const blob = await loadPdfBlob();
        if (!active) return;
        currentUrl = window.URL.createObjectURL(blob);
        setBlobUrl(currentUrl);
      } catch {
        if (!active) return;
        const msg = "Não foi possível carregar o PDF da nota fiscal.";
        setErrorMessage(msg);
        toast.error(msg);
      } finally {
        if (active) setLoading(false);
      }
    }

    fetchPdf();

    return () => {
      active = false;
      if (currentUrl) {
        window.URL.revokeObjectURL(currentUrl);
      }
      setBlobUrl(null);
    };
  }, [open, loadPdfBlob]);

  if (!open) return null;

  const handleDownload = () => {
    if (!blobUrl) return;
    const link = document.createElement("a");
    link.href = blobUrl;
    link.download = fileName || "nota-fiscal.pdf";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className={ui.modalBackdrop} role="dialog" aria-modal="true" aria-label={title}>
      <div className={ui.modalDialog} style={{ maxWidth: 960, width: "95vw" }}>
        <div className={ui.modalHeader}>
          <div className={ui.modalTitleWrap}>
            <SfarIcon name="filePdf" size={18} />
            <h2 className={ui.modalTitle}>{title}</h2>
          </div>
          <button
            type="button"
            className={ui.modalCloseBtn}
            onClick={onClose}
            aria-label="Fechar visualizador de PDF"
          >
            <SfarIcon name="close" size={16} />
          </button>
        </div>

        <div className={ui.modalBody} style={{ padding: 16 }}>
          {loading && <p style={{ margin: 0 }}>Carregando documento PDF...</p>}
          {!loading && errorMessage && (
            <p className={ui.formErrorText} style={{ margin: 0 }}>
              {errorMessage}
            </p>
          )}
          {!loading && !errorMessage && blobUrl && (
            <iframe
              src={blobUrl}
              title={title}
              style={{
                width: "100%",
                height: "68vh",
                border: "1px solid var(--sfar-border)",
                borderRadius: 8,
                backgroundColor: "#FFFFFF",
              }}
            />
          )}
        </div>

        <div className={ui.modalFooter}>
          {blobUrl && (
            <>
              <SfarButton
                variant="secondary"
                icon="eye"
                onClick={() => window.open(blobUrl, "_blank", "noopener,noreferrer")}
              >
                Abrir em nova aba
              </SfarButton>
              <SfarButton variant="primary" icon="arrowDown" onClick={handleDownload}>
                Baixar PDF
              </SfarButton>
            </>
          )}
          <SfarButton variant="ghost" onClick={onClose}>
            Fechar
          </SfarButton>
        </div>
      </div>
    </div>
  );
}

export default PdfViewerModal;
