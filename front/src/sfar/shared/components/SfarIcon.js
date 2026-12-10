import React from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  faArrowDown,
  faArrowLeft,
  faArrowRight,
  faBan,
  faBars,
  faBell,
  faBolt,
  faBoxOpen,
  faBoxesStacked,
  faBuilding,
  faCalendarCheck,
  faCalendarPlus,
  faCalendarXmark,
  faChartColumn,
  faCheck,
  faChevronLeft,
  faChevronRight,
  faCircleCheck,
  faCircleHalfStroke,
  faCircleInfo,
  faClipboardCheck,
  faClipboardList,
  faClock,
  faClockRotateLeft,
  faEye,
  faFileExport,
  faFileInvoice,
  faFilePdf,
  faFilePrescription,
  faFilter,
  faHouse,
  faKitMedical,
  faLock,
  faMagnifyingGlass,
  faPaw,
  faPenToSquare,
  faPills,
  faPlus,
  faPrescriptionBottleMedical,
  faPrint,
  faRotateLeft,
  faShieldHalved,
  faSuitcaseMedical,
  faToggleOff,
  faToggleOn,
  faTrash,
  faTriangleExclamation,
  faTruckField,
  faUserDoctor,
  faWarehouse,
  faXmark,
} from "@fortawesome/free-solid-svg-icons";

const ICONS = {
  arrowDown: faArrowDown,
  arrowLeft: faArrowLeft,
  arrowRight: faArrowRight,
  ban: faBan,
  menu: faBars,
  bell: faBell,
  bolt: faBolt,
  boxOpen: faBoxOpen,
  boxes: faBoxesStacked,
  building: faBuilding,
  calendarCheck: faCalendarCheck,
  calendarPlus: faCalendarPlus,
  calendarXmark: faCalendarXmark,
  chart: faChartColumn,
  check: faCheck,
  chevronLeft: faChevronLeft,
  chevronRight: faChevronRight,
  circleCheck: faCircleCheck,
  circleHalf: faCircleHalfStroke,
  circleInfo: faCircleInfo,
  clipboardCheck: faClipboardCheck,
  clipboardList: faClipboardList,
  clock: faClock,
  clockRotateLeft: faClockRotateLeft,
  eye: faEye,
  fileExport: faFileExport,
  fileInvoice: faFileInvoice,
  filePdf: faFilePdf,
  filePrescription: faFilePrescription,
  filter: faFilter,
  home: faHouse,
  kitMedical: faKitMedical,
  lock: faLock,
  search: faMagnifyingGlass,
  paw: faPaw,
  edit: faPenToSquare,
  pills: faPills,
  plus: faPlus,
  pharmacy: faPrescriptionBottleMedical,
  print: faPrint,
  rotateLeft: faRotateLeft,
  shield: faShieldHalved,
  suitcaseMedical: faSuitcaseMedical,
  toggleOff: faToggleOff,
  toggleOn: faToggleOn,
  trash: faTrash,
  warning: faTriangleExclamation,
  supplier: faTruckField,
  doctor: faUserDoctor,
  warehouse: faWarehouse,
  close: faXmark,
};

function SfarIcon({ name, size = 16, className = "", style = {}, ...rest }) {
  const icon = ICONS[name];
  if (!icon) {
    return null;
  }
  return (
    <FontAwesomeIcon
      icon={icon}
      className={className}
      style={{ width: size, height: size, fontSize: size, flexShrink: 0, ...style }}
      aria-hidden="true"
      {...rest}
    />
  );
}

export default SfarIcon;
