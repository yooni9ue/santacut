import type { SelectHTMLAttributes } from "react";

export function FlowSelect({ children, className, value, ...props }: SelectHTMLAttributes<HTMLSelectElement>) {
  return <div className={`flow-custom-select ${className ?? ""}`} data-selected={value != null && value !== ""}>
    <select value={value} {...props}>{children}</select>
    <span className="flow-custom-select-icon" aria-hidden="true"><svg viewBox="0 0 20 20" fill="none"><path d="m5 7.5 5 5 5-5" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" /></svg></span>
  </div>;
}
