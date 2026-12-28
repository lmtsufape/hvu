// pages/_document.js
import { Html, Head, Main, NextScript } from "next/document";

export default function Document() {
  return (
    <Html>
      <Head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link
          rel="preconnect"
          href="https://fonts.gstatic.com"
          crossOrigin="true"
        />
        <link
          href="https://fonts.googleapis.com/css2?family=Poppins:ital,wght@0,100;0,200;0,300;0,400;0,500;0,600;0,700;0,800;0,900;1,100;1,200;1,300;1,400;1,500;1,600;1,700;1,800;1,900&display=swap"
          rel="stylesheet"
        />
        <script
          defer="defer"
          src="//barra.brasil.gov.br/barra_2.0.js"
          type="text/javascript"
        ></script>
        <style
          dangerouslySetInnerHTML={{
            __html: `
          html, body {
            margin: 0;
            padding: 0;
            background-color: #FFFFFF;
          }
          body {
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            overflow-x: clip;
          }
          body.hvu-has-sidebar {
            padding-left: var(--hvu-sidebar-width, 260px) !important;
            transition: padding-left 200ms ease;
            box-sizing: border-box;
          }
          @media (max-width: 900px) {
            body.hvu-has-sidebar {
              padding-left: 0 !important;
            }
          }
          #__next {
            flex: 1;
            display: flex;
            flex-direction: column;
            min-width: 0;
            width: 100%;
          }
          body > div:has(> [vw]),
          #vlibras-access-wrapper {
            position: fixed;
            width: 0;
            height: 0;
            margin: 0 !important;
            padding: 0 !important;
          }
          div[vw] {
            position: fixed;
            margin: 0 !important;
            padding: 0 !important;
          }
          div[vw] .vw-links,
          div[vw] .vw-links ul {
            margin: 0 !important;
            padding: 0 !important;
          }
          body > next-route-announcer {
            margin: 0 !important;
            padding: 0 !important;
          }
        `,
          }}
        />
      </Head>
      <body>
        <div
          id="barra-brasil"
          style={{
            background: "#7F7F7F",
            height: "20px",
            padding: "0 0 0 10px",
            display: "block",
            overflow: "hidden",
          }}
        >
          <ul
            id="menu-barra-temp"
            style={{ listStyle: "none", margin: 0, padding: 0 }}
          >
            <li
              style={{
                display: "inline-block",
                lineHeight: "20px",
                paddingRight: "10px",
                marginRight: "10px",
                borderRight: "1px solid #EDEDED",
              }}
            >
              <a
                href="http://brasil.gov.br"
                style={{
                  fontFamily: "sans,sans-serif",
                  textDecoration: "none",
                  color: "white",
                }}
              >
                Portal do Governo Brasileiro
              </a>
            </li>
          </ul>
        </div>
        <Main />
        <NextScript />
      </body>
    </Html>
  );
}
