import { useRouter } from 'next/router';
import Image from "next/image";
import styles from "./index.module.css";
import { LoginGreenButton } from '../../GreenButton';
import { LoginWhiteButton } from '../../WhiteButton';
import { CadastrolWhiteButton } from '../../WhiteButton';
import LogoLAPA from '../LogoLAPA/logo_lapa';
import AppSidebar from '../../AppSidebar';

//Header com botão de login e cadastro
export function Header01() {
    const router = useRouter();
    return (
        <header className={styles.header}>

            <div className={styles.boxlogo}>
                < LogoLAPA />
            </div>

            <div className={styles.box_buttons} >
                <button type="button" className="btn btn-outline-success" id={styles.white_button}>Cadastre-se</button>
                < LoginGreenButton />
            </div>

        </header>
    );
}

//Header com botão de Home e Sistema
export function Header02() {
    const router = useRouter();
    return (
        <header className={styles.header}>

            <div className={styles.boxlogo}>
                < LogoLAPA />
            </div>

            <div className={styles.box_buttons} >
                <button type="button" className="btn btn-link" id={styles.black_button_decoration} onClick={(e) => router.push("/lapa")}>Home</button>
                <button type="button" className="btn btn-link" id={styles.black_button_decoration} onClick={(e) => router.push("/lapa/system")}>Sistema</button>
            </div>

        </header>
    );
}

//Header autenticado LAPA — unificado na barra lateral vertical (AppSidebar)
export function Header03() {
    return <AppSidebar variant="lapa" />;
}
