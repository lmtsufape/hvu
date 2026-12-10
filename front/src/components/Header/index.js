import { useRouter } from "next/router";
import Link from "next/link";
import Image from "next/image";
import styles from "./index.module.css";
import { LoginGreenButton } from "../GreenButton";
import { LoginWhiteButton } from "../WhiteButton";
import AppSidebar from "../AppSidebar";

//Header com botão de login e cadastro
export function Header01() {
  return (
    <div className={styles.headerWrapper}>
      <header className={styles.header}>
        <div className={styles.boxlogo}>
          <div>
            <Image
              src="/hvu_black_logo.svg"
              alt="Logo HVU"
              width={116.94}
              height={72.54}
            />
          </div>
          <div>
            <h2 className={styles.hvu}>
              Hospital Veterinário Universitário da UFAPE
            </h2>
          </div>
        </div>

        <div className={styles.box_buttons}>
          <button
            type="button"
            className="btn btn-outline-success"
            id={styles.white_button}
          >
            Cadastre-se
          </button>
          <LoginGreenButton />
        </div>
      </header>
    </div>
  );
}

//Header com botão de Home e Sistema
export function Header02() {
  const router = useRouter();

  return (
    <div className={styles.headerWrapper}>
      <header className={styles.headerLogin}>
        <div className={styles.logosWrapper}>
          <Link
            href={"/"}
            className={styles.boxlogo}
            style={{ textDecoration: "none" }}
          >
            <div>
              <img
                src="/hvu_black_logo.svg"
                alt="Logo HVU"
                width={100}
                height={72.54}
              />
            </div>
            <div>
              <h2 className={styles.hvu}>
                Hospital Veterinário Universitário da UFAPE
              </h2>
            </div>
          </Link>

          <Link href="/lapa" target="_blank" rel="noopener noreferrer">
            <div>
              <img
                src="/images/logoLAPA.svg" // Caminho da nova logo
                alt="Logo da Patologia"
                width={200}
                height={70}
              />
            </div>
          </Link>
        </div>

        <div className={styles.box_buttons}>
          <button
            type="button"
            className="btn btn-link"
            id={styles.black_button_decoration}
            onClick={(e) => router.push("/")}
          >
            Home
          </button>
          <button
            type="button"
            className="btn btn-link"
            id={styles.black_button_decoration}
            onClick={(e) => router.push("/system")}
          >
            Sistema
          </button>

          <button
            type="button"
            className="btn btn-link"
            id={styles.black_button_decoration}
            onClick={(e) => router.push("/contato")}
          >
            Contato
          </button>
        </div>
      </header>
    </div>
  );
}

//Header autenticado — unificado na barra lateral vertical (AppSidebar)
export function Header03() {
  return <AppSidebar />;
}

//Header botão de login
export function Header04() {
  const router = useRouter();
  return (
    <div className={styles.headerWrapper}>
      <header className={styles.header}>
        <div className={styles.boxlogo}>
          <div>
            <Image
              src="/hvu_black_logo.svg"
              alt="Logo HVU"
              width={116.94}
              height={72.54}
            />
          </div>
          <div>
            <h2 className={styles.hvu}>
              Hospital Veterinário Universitário da UFAPE
            </h2>
          </div>
        </div>

        <div className={styles.box_buttons}>
          <LoginWhiteButton />
        </div>
      </header>
    </div>
  );
}
