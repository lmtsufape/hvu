import React from "react";
import SfarIcon from "./SfarIcon";
import styles from "./SfarUi.module.css";

export function PageHeader({ icon, title, subtitle, actions }) {
  return (
    <div className={styles.pageHeader}>
      <div className={styles.pageHeaderLeft}>
        <div className={styles.pageTitleRow}>
          {icon && (
            <span className={styles.pageTitleIcon}>
              <SfarIcon name={icon} size={20} />
            </span>
          )}
          <h1 className={styles.pageTitle}>{title}</h1>
        </div>
        {subtitle && <p className={styles.pageSubtitle}>{subtitle}</p>}
      </div>
      {actions && <div className={styles.pageActions}>{actions}</div>}
    </div>
  );
}

export function SfarButton({
  variant = "primary",
  size = "md",
  icon,
  children,
  className = "",
  ...rest
}) {
  const variantClass = {
    primary: styles.btnPrimary,
    secondary: styles.btnSecondary,
    ghost: styles.btnGhost,
    danger: styles.btnDanger,
    dangerSolid: styles.btnDangerSolid,
  }[variant] || styles.btnPrimary;

  return (
    <button
      type="button"
      className={`${styles.btn} ${variantClass} ${size === "sm" ? styles.btnSm : ""} ${className}`}
      {...rest}
    >
      {icon && <SfarIcon name={icon} size={size === "sm" ? 13 : 15} />}
      <span>{children}</span>
    </button>
  );
}

export function KpiCard({
  label,
  value,
  hint,
  icon,
  tone = "primary",
  onClick,
}) {
  const Tag = onClick ? "button" : "div";
  return (
    <Tag
      type={onClick ? "button" : undefined}
      onClick={onClick}
      className={`${styles.kpiCard} ${styles[`kpi_${tone}`] || ""} ${
        onClick ? styles.kpiCardClickable : ""
      }`}
    >
      <div className={styles.kpiContent}>
        <span className={styles.kpiLabel}>{label}</span>
        <span className={styles.kpiValue}>{value}</span>
        {hint && <span className={styles.kpiHint}>{hint}</span>}
      </div>
      {icon && (
        <span className={`${styles.kpiIconCircle} ${styles[`kpiIcon_${tone}`] || ""}`}>
          <SfarIcon name={icon} size={20} />
        </span>
      )}
    </Tag>
  );
}

export function StatusBadge({ tone = "neutral", icon, children }) {
  return (
    <span className={`${styles.badge} ${styles[`badge_${tone}`] || styles.badge_neutral}`}>
      {icon && <SfarIcon name={icon} size={12} />}
      <span>{children}</span>
    </span>
  );
}

export function FilterBar({ children }) {
  return <div className={styles.filterBar}>{children}</div>;
}

export function EmptyState({ icon = "boxes", title, description, action }) {
  return (
    <div className={styles.emptyState}>
      <div className={styles.emptyIcon}>
        <SfarIcon name={icon} size={22} />
      </div>
      <h3 className={styles.emptyTitle}>{title}</h3>
      {description && <p className={styles.emptyDesc}>{description}</p>}
      {action}
    </div>
  );
}

export function DataTable({
  columns,
  data,
  loading = false,
  rowKey = (item) => item.id,
  emptyTitle = "Nenhum registro encontrado",
  emptyDescription = "",
  emptyIcon = "boxes",
  emptyAction,
  footerText,
}) {
  return (
    <div className={styles.tableCard}>
      {loading ? (
        <EmptyState
          icon="clock"
          title="Carregando registros..."
          description="Aguarde enquanto os dados são carregados."
        />
      ) : data.length === 0 ? (
        <EmptyState
          icon={emptyIcon}
          title={emptyTitle}
          description={emptyDescription}
          action={emptyAction}
        />
      ) : (
        <>
          <div className={styles.tableScroll}>
            <table className={styles.table}>
              <thead>
                <tr>
                  {columns.map((col) => (
                    <th
                      key={col.key}
                      className={col.align === "right" ? styles.alignRight : ""}
                    >
                      {col.label}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {data.map((row, idx) => (
                  <tr key={rowKey(row, idx)}>
                    {columns.map((col) => (
                      <td
                        key={col.key}
                        className={col.align === "right" ? styles.alignRight : ""}
                      >
                        {col.render ? col.render(row) : row[col.key]}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {footerText && <div className={styles.tableFooter}>{footerText}</div>}
        </>
      )}
    </div>
  );
}

export function ConfirmModal({
  open,
  title,
  description,
  confirmLabel = "Confirmar",
  cancelLabel = "Cancelar",
  danger = false,
  isSubmitting = false,
  onConfirm,
  onClose,
}) {
  if (!open) return null;

  return (
    <div className={styles.modalBackdrop} role="dialog" aria-modal="true">
      <div className={styles.modalDialog}>
        <div className={styles.modalHeader}>
          <div className={styles.modalTitleWrap}>
            <SfarIcon name={danger ? "warning" : "circleInfo"} size={18} />
            <h2 className={styles.modalTitle}>{title}</h2>
          </div>
          <button
            type="button"
            className={styles.modalCloseBtn}
            onClick={onClose}
            disabled={isSubmitting}
            aria-label="Fechar modal"
          >
            <SfarIcon name="close" size={16} />
          </button>
        </div>
        <div className={styles.modalBody}>{description}</div>
        <div className={styles.modalFooter}>
          <SfarButton variant="ghost" onClick={onClose} disabled={isSubmitting}>
            {cancelLabel}
          </SfarButton>
          <SfarButton
            variant={danger ? "dangerSolid" : "primary"}
            icon={danger ? "trash" : "check"}
            onClick={onConfirm}
            disabled={isSubmitting}
          >
            {isSubmitting ? "Processando..." : confirmLabel}
          </SfarButton>
        </div>
      </div>
    </div>
  );
}

export { styles as sfarUiStyles };
