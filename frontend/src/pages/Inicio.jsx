import logo from '../assets/marca/logo-horizontal.svg';
import './Inicio.css';

function Seta() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M5 12h14M13 5l7 7-7 7" />
    </svg>
  );
}

function IconeWhatsApp() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path
        fill="currentColor"
        d="M12.04 2a9.86 9.86 0 0 0-8.45 14.95L2.5 22l5.2-1.36A9.96 9.96 0 1 0 12.04 2Zm0 18.18a8.2 8.2 0 0 1-4.18-1.14l-.3-.18-3.09.81.82-3.01-.2-.31a8.18 8.18 0 1 1 6.95 3.83Zm4.49-6.13c-.25-.13-1.48-.73-1.71-.81-.23-.08-.4-.13-.56.13-.17.25-.65.81-.8.98-.15.17-.3.19-.55.06-.25-.13-1.06-.39-2.02-1.24-.75-.67-1.25-1.49-1.4-1.74-.15-.25-.02-.39.11-.52.11-.11.25-.3.37-.45.12-.15.16-.25.25-.42.08-.17.04-.31-.02-.44-.06-.13-.56-1.35-.77-1.85-.2-.48-.41-.42-.56-.43h-.48c-.17 0-.44.06-.67.31-.23.25-.88.86-.88 2.08s.9 2.41 1.03 2.58c.13.17 1.77 2.7 4.29 3.79.6.26 1.07.42 1.44.54.6.19 1.15.16 1.58.1.48-.07 1.48-.61 1.69-1.19.21-.59.21-1.09.15-1.19-.06-.1-.23-.17-.48-.29Z"
      />
    </svg>
  );
}

function IconeInstagram() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3" y="3" width="18" height="18" rx="5" />
      <circle cx="12" cy="12" r="4" />
      <circle className="instagram-ponto" cx="17.5" cy="6.5" r="1" />
    </svg>
  );
}

export default function Inicio() {
  return (
    <main className="landing-metalab">
      <div className="landing-shell">
        <header className="landing-header">
          <a className="landing-brand" href="/" aria-label="MetaLab, início">
            <img src={logo} alt="MetaLab" />
          </a>

          <a className="landing-header-access" href="/painel/entrar">
            Acessar painel
            <Seta />
          </a>
        </header>

        <section className="landing-hero" aria-labelledby="landing-titulo">
          <div className="landing-intro">
            <div className="landing-eyebrow">
              <span className="landing-eyebrow-dot" />
              TECNOLOGIA PARA CONECTAR PESSOAS
            </div>

            <h1 id="landing-titulo">
              Ideias que conectam.
              <span>Experiências que marcam.</span>
            </h1>

            <p className="landing-description">
              A MetaLab transforma campanhas e eventos em experiências mais
              organizadas. Reunimos inscrições por QR Code, acompanhamento de
              participantes e sorteios em um só lugar.
            </p>

            <div className="landing-feature-grid">
              <article className="landing-feature">
                <span className="landing-feature-number">01</span>
                <div>
                  <h2>Campanhas</h2>
                  <p>Crie e organize suas ações.</p>
                </div>
              </article>

              <article className="landing-feature">
                <span className="landing-feature-number">02</span>
                <div>
                  <h2>Participantes</h2>
                  <p>Acompanhe as inscrições.</p>
                </div>
              </article>

              <article className="landing-feature">
                <span className="landing-feature-number">03</span>
                <div>
                  <h2>Sorteios</h2>
                  <p>Conduza cada etapa pelo painel.</p>
                </div>
              </article>
            </div>
          </div>

          <aside className="landing-access-card" aria-labelledby="access-title">
            <div className="landing-card-top">
              <span className="landing-card-label">ÁREA DA EQUIPE</span>
              <span className="landing-card-mark" aria-hidden="true">
                <svg viewBox="0 0 24 24">
                  <path d="M7 10V7a5 5 0 0 1 10 0v3" />
                  <rect x="4" y="10" width="16" height="11" rx="2" />
                  <circle cx="12" cy="15.5" r="1" />
                  <path d="M12 16.5v1.5" />
                </svg>
              </span>
            </div>

            <div className="landing-card-icon" aria-hidden="true">
              <span>M</span>
            </div>

            <h2 id="access-title">Seu painel começa aqui.</h2>
            <p className="landing-card-description">
              Entre com sua conta da equipe para gerenciar campanhas,
              acompanhar participantes e realizar sorteios.
            </p>

            <a className="landing-login-button" href="/painel/entrar">
              Entrar no sistema
              <Seta />
            </a>

            <div className="landing-card-footnote">
              <span className="landing-footnote-line" />
              Acesso exclusivo para usuários cadastrados.
            </div>
          </aside>
        </section>

        <footer className="landing-footer">
          <div className="landing-footer-about">
            <strong>METALAB</strong>
            <span>Conectando tecnologia, campanhas e pessoas.</span>
          </div>

          <div className="landing-footer-social">
            <span className="landing-social-title">Fale com a gente</span>
            <div className="landing-social-links">
              <a
                href="https://wa.me/5561997334499"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="Fale com a MetaLab pelo WhatsApp"
              >
                <IconeWhatsApp />
                <span>WhatsApp</span>
              </a>

              <a
                href="https://www.instagram.com/metalab_df/"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="Siga a MetaLab no Instagram"
              >
                <IconeInstagram />
                <span>Instagram</span>
              </a>
            </div>
          </div>

          <p className="landing-copyright">
            © {new Date().getFullYear()} MetaLab. Todos os direitos reservados.
          </p>
        </footer>
      </div>
    </main>
  );
}
