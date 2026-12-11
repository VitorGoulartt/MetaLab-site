import logo from '../assets/marca/logo-horizontal.svg';
import './Inicio.css';

function IconeSeta() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M5 12h14M13 5l7 7-7 7" />
    </svg>
  );
}

function IconeQr() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3" y="3" width="7" height="7" rx="1" />
      <rect x="14" y="3" width="7" height="7" rx="1" />
      <rect x="3" y="14" width="7" height="7" rx="1" />
      <path d="M14 14h3v3h-3zM20 14v2M14 20h2M19 19h2v2h-2z" />
    </svg>
  );
}

function IconePessoas() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="9" cy="8" r="3.2" />
      <path d="M3.5 20v-1.4A4.6 4.6 0 0 1 8.1 14h1.8a4.6 4.6 0 0 1 4.6 4.6V20zM16 5.2a3.1 3.1 0 0 1 0 5.9M16.2 14.2a4.5 4.5 0 0 1 4.3 4.4V20h-3" />
    </svg>
  );
}

function IconeSorteio() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="m12 3 2.1 4.3 4.7.7-3.4 3.3.8 4.7-4.2-2.2-4.2 2.2.8-4.7-3.4-3.3 4.7-.7z" />
      <path d="m19 16 .9 1.8 2.1.3-1.5 1.5.4 2.1-1.9-1-1.9 1 .4-2.1-1.5-1.5 2.1-.3z" />
    </svg>
  );
}

function IconeWhatsApp() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path fill="currentColor" d="M12.04 2a9.86 9.86 0 0 0-8.45 14.95L2.5 22l5.2-1.36A9.96 9.96 0 1 0 12.04 2Zm0 18.18a8.2 8.2 0 0 1-4.18-1.14l-.3-.18-3.09.81.82-3.01-.2-.31a8.18 8.18 0 1 1 6.95 3.83Zm4.49-6.13c-.25-.13-1.48-.73-1.71-.81-.23-.08-.4-.13-.56.13-.17.25-.65.81-.8.98-.15.17-.3.19-.55.06-.25-.13-1.06-.39-2.02-1.24-.75-.67-1.25-1.49-1.4-1.74-.15-.25-.02-.39.11-.52.11-.11.25-.3.37-.45.12-.15.16-.25.25-.42.08-.17.04-.31-.02-.44-.06-.13-.56-1.35-.77-1.85-.2-.48-.41-.42-.56-.43h-.48c-.17 0-.44.06-.67.31-.23.25-.88.86-.88 2.08s.9 2.41 1.03 2.58c.13.17 1.77 2.7 4.29 3.79.6.26 1.07.42 1.44.54.6.19 1.15.16 1.58.1.48-.07 1.48-.61 1.69-1.19.21-.59.21-1.09.15-1.19-.06-.1-.23-.17-.48-.29Z"/>
    </svg>
  );
}

function IconeInstagram() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3" y="3" width="18" height="18" rx="5" />
      <circle cx="12" cy="12" r="4" />
      <circle cx="17.5" cy="6.5" r="1" className="inicio-instagram-ponto" />
    </svg>
  );
}

export default function Inicio() {
  return (
    <main className="inicio-landing">
      <div className="inicio-shell">
        <header className="inicio-header">
          <a className="inicio-marca" href="/" aria-label="MetaLab - início">
            <img src={logo} alt="MetaLab" />
          </a>

          <nav className="inicio-nav" aria-label="Navegação principal">
            <a href="#plataforma">A plataforma</a>
            <a href="#como-funciona">Como funciona</a>
            <a className="inicio-nav-acesso" href="/painel/entrar">
              Acessar sistema
              <IconeSeta />
            </a>
          </nav>
        </header>

        <section className="inicio-hero" aria-labelledby="inicio-titulo">
          <div className="inicio-hero-texto">
            <span className="inicio-sobrelinha">
              <span /> TECNOLOGIA • CAMPANHAS • EXPERIÊNCIAS
            </span>

            <h1 id="inicio-titulo">
              Sua campanha,
              <span>mais conectada.</span>
            </h1>

            <p className="inicio-resumo">
              A MetaLab organiza a participação do público em campanhas e eventos.
              Do cadastro pelo QR Code ao acompanhamento dos participantes e à
              realização dos sorteios, tudo acontece em um só lugar.
            </p>

            <div className="inicio-acoes">
              <a href="/painel/entrar" className="inicio-botao-principal">
                Entrar na plataforma
                <IconeSeta />
              </a>
              <a href="#plataforma" className="inicio-botao-secundario">
                Conhecer a MetaLab
              </a>
            </div>

            <div className="inicio-nota">
              <span className="inicio-nota-ponto" />
              Ambiente de acesso exclusivo para a equipe MetaLab.
            </div>
          </div>

          <aside className="inicio-visual" aria-label="Visão geral da plataforma MetaLab">
            <div className="inicio-visual-topo">
              <span className="inicio-visual-indicador" />
              <span>PLATAFORMA METALAB</span>
              <span className="inicio-visual-versao">PAINEL</span>
            </div>
            <div className="inicio-visual-titulo">
              <span>GESTÃO DE CAMPANHAS</span>
              <strong>Uma jornada simples, do início ao sorteio.</strong>
            </div>
            <div className="inicio-fluxo">
              <div className="inicio-fluxo-item">
                <span className="inicio-fluxo-icone"><IconeQr /></span>
                <span className="inicio-fluxo-numero">01</span>
                <div><strong>Inscrição</strong><small>QR Code da campanha</small></div>
                <span className="inicio-fluxo-ok">✓</span>
              </div>
              <div className="inicio-fluxo-linha" />
              <div className="inicio-fluxo-item">
                <span className="inicio-fluxo-icone"><IconePessoas /></span>
                <span className="inicio-fluxo-numero">02</span>
                <div><strong>Participantes</strong><small>Organização e consulta</small></div>
                <span className="inicio-fluxo-ok">✓</span>
              </div>
              <div className="inicio-fluxo-linha" />
              <div className="inicio-fluxo-item">
                <span className="inicio-fluxo-icone"><IconeSorteio /></span>
                <span className="inicio-fluxo-numero">03</span>
                <div><strong>Sorteio</strong><small>Resultado e ganhadores</small></div>
                <span className="inicio-fluxo-ok">✓</span>
              </div>
            </div>
            <div className="inicio-visual-rodape">
              <span>FLUXO DA CAMPANHA</span>
              <span>INSCRIÇÃO → GESTÃO → RESULTADO</span>
            </div>
          </aside>
        </section>

        <section className="inicio-plataforma" id="plataforma">
          <div className="inicio-secao-cabecalho">
            <span className="inicio-sobrelinha">O QUE VOCÊ ENCONTRA</span>
            <h2>Uma plataforma para cuidar de cada etapa.</h2>
            <p>Ferramentas reunidas para facilitar a operação das campanhas da MetaLab.</p>
          </div>

          <div className="inicio-recursos">
            <article className="inicio-recurso">
              <span className="inicio-recurso-icone"><IconeQr /></span>
              <span className="inicio-recurso-numero">01 / INSCRIÇÃO</span>
              <h3>Cadastro por QR Code</h3>
              <p>O participante acessa a campanha pelo celular e realiza sua inscrição em uma página própria.</p>
            </article>
            <article className="inicio-recurso">
              <span className="inicio-recurso-icone"><IconePessoas /></span>
              <span className="inicio-recurso-numero">02 / ORGANIZAÇÃO</span>
              <h3>Gestão de participantes</h3>
              <p>A equipe consulta inscrições e acompanha quem está apto a participar de cada campanha.</p>
            </article>
            <article className="inicio-recurso">
              <span className="inicio-recurso-icone"><IconeSorteio /></span>
              <span className="inicio-recurso-numero">03 / RESULTADO</span>
              <h3>Sorteios organizados</h3>
              <p>Os operadores realizam sorteios pelo painel, com registro dos resultados e dos ganhadores.</p>
            </article>
          </div>
        </section>

        <section className="inicio-equipe" id="como-funciona">
          <div>
            <span className="inicio-sobrelinha">ÁREA DA EQUIPE</span>
            <h2>O trabalho continua no painel.</h2>
            <p>
              Administradores, operadores e suporte acessam as ferramentas de acordo
              com suas permissões. Entre para continuar de onde paramos.
            </p>
          </div>
          <a href="/painel/entrar" className="inicio-equipe-botao">
            Acessar o sistema
            <IconeSeta />
          </a>
        </section>

        <footer className="inicio-rodape">
          <div className="inicio-rodape-marca">
            <img src={logo} alt="MetaLab" />
            <span>Campanhas mais simples. Experiências mais conectadas.</span>
          </div>

          <div className="inicio-contato">
            <span>FALE COM A METALAB</span>
            <div className="inicio-redes">
              <a href="https://wa.me/5561997334499" target="_blank" rel="noopener noreferrer">
                <IconeWhatsApp />
                WhatsApp
              </a>
              <a href="https://www.instagram.com/metalab_df/" target="_blank" rel="noopener noreferrer">
                <IconeInstagram />
                Instagram
              </a>
            </div>
          </div>

          <p className="inicio-copy">© {new Date().getFullYear()} MetaLab. Todos os direitos reservados.</p>
        </footer>
      </div>
    </main>
  );
}
