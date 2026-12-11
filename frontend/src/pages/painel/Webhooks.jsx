import { useCallback, useEffect, useState } from 'react';
import {
  alterarStatusWebhook,
  criarWebhook,
  listarWebhooks,
} from '../../services/api.js';
import './Webhooks.css';

const EVENTOS = [
  {
    valor: 'participacao.criada',
    titulo: 'Nova participação',
    descricao: 'Quando uma pessoa conclui a inscrição em uma campanha.',
  },
  {
    valor: 'sorteio.realizado',
    titulo: 'Sorteio realizado',
    descricao: 'Quando o resultado e os ganhadores são registrados.',
  },
];

const FORMULARIO_INICIAL = {
  nome: '',
  url: '',
  eventos: ['participacao.criada'],
};

function formatarData(data) {
  if (!data) return '—';
  return new Date(data).toLocaleString('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'short',
  });
}

export default function Webhooks() {
  const [webhooks, setWebhooks] = useState([]);
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL);
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [alterandoId, setAlterandoId] = useState(null);
  const [erro, setErro] = useState('');
  const [sucesso, setSucesso] = useState('');
  const [webhookCriado, setWebhookCriado] = useState(null);
  const [copiado, setCopiado] = useState(false);

  const carregarWebhooks = useCallback(async () => {
    setErro('');
    try {
      const dados = await listarWebhooks();
      setWebhooks(Array.isArray(dados) ? dados : []);
    } catch (error) {
      setErro(error.message || 'Não foi possível carregar os webhooks.');
    } finally {
      setCarregando(false);
    }
  }, []);

  useEffect(() => {
    carregarWebhooks();
  }, [carregarWebhooks]);

  function atualizarCampo(campo, valor) {
    setFormulario((atual) => ({ ...atual, [campo]: valor }));
  }

  function alternarEvento(valor) {
    setFormulario((atual) => ({
      ...atual,
      eventos: atual.eventos.includes(valor)
        ? atual.eventos.filter((evento) => evento !== valor)
        : [...atual.eventos, valor],
    }));
  }

  async function salvar(event) {
    event.preventDefault();
    setErro('');
    setSucesso('');

    if (formulario.eventos.length === 0) {
      setErro('Selecione pelo menos um evento para receber.');
      return;
    }

    setSalvando(true);
    try {
      const criado = await criarWebhook({
        nome: formulario.nome.trim(),
        url: formulario.url.trim(),
        eventos: formulario.eventos,
      });

      setWebhookCriado(criado);
      setCopiado(false);
      setFormulario(FORMULARIO_INICIAL);
      setSucesso('Destino cadastrado. Copie e guarde o segredo abaixo; ele não será exibido novamente.');
      await carregarWebhooks();
    } catch (error) {
      setErro(error.message || 'Não foi possível cadastrar o webhook.');
    } finally {
      setSalvando(false);
    }
  }

  async function alternarStatus(webhook) {
    setErro('');
    setSucesso('');
    setAlterandoId(webhook.id);

    try {
      const atualizado = await alterarStatusWebhook(webhook.id, !webhook.ativo);
      setWebhooks((atuais) => atuais.map((item) => (
        item.id === atualizado.id ? atualizado : item
      )));
      setSucesso('Webhook ' + (atualizado.ativo ? 'ativado' : 'desativado') + ' com sucesso.');
    } catch (error) {
      setErro(error.message || 'Não foi possível alterar o status.');
    } finally {
      setAlterandoId(null);
    }
  }

  async function copiarSegredo() {
    if (!webhookCriado?.segredo) return;

    try {
      await navigator.clipboard.writeText(webhookCriado.segredo);
      setCopiado(true);
    } catch {
      setCopiado(false);
      setErro('Não foi possível copiar automaticamente. Selecione o segredo e copie manualmente.');
    }
  }

  function dispensarSegredo() {
    setWebhookCriado(null);
    setCopiado(false);
  }

  return (
    <main className="webhooks-pagina">
      <header className="webhooks-cabecalho">
        <div>
          <p className="webhooks-sobrelinha">INTEGRAÇÕES • ADMINISTRAÇÃO</p>
          <h1 className="titulo-painel">Webhooks</h1>
          <p className="intro">
            Conecte a MetaLab a outros sistemas e envie eventos automaticamente.
          </p>
        </div>
        <div className="webhooks-total">
          <strong>{webhooks.length}</strong>
          <span>{webhooks.length === 1 ? 'destino cadastrado' : 'destinos cadastrados'}</span>
        </div>
      </header>

      {erro && <div className="webhooks-alerta erro" role="alert">{erro}</div>}
      {sucesso && <div className="webhooks-alerta sucesso" role="status">{sucesso}</div>}

      {webhookCriado && (
        <section className="webhooks-segredo" aria-labelledby="webhooks-segredo-titulo">
          <div>
            <p className="webhooks-sobrelinha">SEGREDO GERADO</p>
            <h2 id="webhooks-segredo-titulo">Guarde este segredo agora</h2>
            <p>
              Ele é exibido apenas nesta confirmação. Cadastre-o no sistema que receberá
              os eventos para validar a assinatura das requisições.
            </p>
            <code className="webhooks-segredo-valor">{webhookCriado.segredo}</code>
            <div className="webhooks-segredo-acoes">
              <button type="button" className="webhooks-botao-principal" onClick={copiarSegredo}>
                {copiado ? 'Segredo copiado' : 'Copiar segredo'}
              </button>
              <button type="button" className="webhooks-botao-secundario" onClick={dispensarSegredo}>
                Já guardei
              </button>
            </div>
          </div>
          <span className="webhooks-segredo-icone" aria-hidden="true">!</span>
        </section>
      )}

      <section className="webhooks-formulario-card">
        <div className="webhooks-secao-titulo">
          <div>
            <p className="webhooks-sobrelinha">NOVO DESTINO</p>
            <h2>Adicionar integração</h2>
          </div>
          <span className="webhooks-etiqueta-segura">HTTPS obrigatório</span>
        </div>

        <form onSubmit={salvar} className="webhooks-formulario">
          <label className="webhooks-campo">
            Nome da integração
            <input
              type="text"
              value={formulario.nome}
              onChange={(event) => atualizarCampo('nome', event.target.value)}
              placeholder="Ex.: CRM, planilha de controle..."
              maxLength={100}
              required
            />
          </label>

          <label className="webhooks-campo">
            URL de destino
            <input
              type="url"
              value={formulario.url}
              onChange={(event) => atualizarCampo('url', event.target.value)}
              placeholder="https://seusistema.com/webhooks/metalab"
              maxLength={500}
              pattern="https://.*"
              title="Informe uma URL iniciada por https://"
              required
            />
            <small>O endpoint precisa aceitar requisições POST por HTTPS.</small>
          </label>

          <fieldset className="webhooks-eventos">
            <legend>Quais eventos devem ser enviados?</legend>
            {EVENTOS.map((evento) => (
              <label className="webhooks-evento-opcao" key={evento.valor}>
                <input
                  type="checkbox"
                  checked={formulario.eventos.includes(evento.valor)}
                  onChange={() => alternarEvento(evento.valor)}
                />
                <span>
                  <strong>{evento.titulo}</strong>
                  <small>{evento.descricao}</small>
                  <code>{evento.valor}</code>
                </span>
              </label>
            ))}
          </fieldset>

          <div className="webhooks-formulario-rodape">
            <p>O segredo será gerado automaticamente e armazenado cifrado.</p>
            <button type="submit" className="webhooks-botao-principal" disabled={salvando}>
              {salvando ? 'Cadastrando...' : 'Cadastrar webhook'}
            </button>
          </div>
        </form>
      </section>

      <section className="webhooks-lista">
        <div className="webhooks-secao-titulo">
          <div>
            <p className="webhooks-sobrelinha">DESTINOS CONFIGURADOS</p>
            <h2>Suas integrações</h2>
          </div>
          <button type="button" className="webhooks-atualizar" onClick={carregarWebhooks} disabled={carregando}>
            Atualizar lista
          </button>
        </div>

        {carregando ? (
          <p className="webhooks-vazio">Carregando integrações...</p>
        ) : webhooks.length === 0 ? (
          <div className="webhooks-vazio">
            <strong>Nenhum webhook cadastrado</strong>
            <span>Adicione um destino para começar a enviar eventos da MetaLab.</span>
          </div>
        ) : (
          <div className="webhooks-lista-itens">
            {webhooks.map((webhook) => (
              <article className="webhooks-item" key={webhook.id}>
                <div className="webhooks-item-principal">
                  <div className="webhooks-item-titulo">
                    <h3>{webhook.nome}</h3>
                    <span className={'webhooks-status ' + (webhook.ativo ? 'ativo' : 'inativo')}>
                      {webhook.ativo ? 'Ativo' : 'Desativado'}
                    </span>
                  </div>
                  <p className="webhooks-url">{webhook.url}</p>
                  <div className="webhooks-eventos-lista">
                    {(webhook.eventos || []).map((evento) => (
                      <code key={evento}>{evento}</code>
                    ))}
                  </div>
                  <small className="webhooks-criado">Criado em {formatarData(webhook.criadoEm)}</small>
                </div>
                <button
                  type="button"
                  className={'webhooks-botao-status ' + (webhook.ativo ? 'desativar' : 'ativar')}
                  onClick={() => alternarStatus(webhook)}
                  disabled={alterandoId === webhook.id}
                >
                  {alterandoId === webhook.id
                    ? 'Atualizando...'
                    : webhook.ativo ? 'Desativar' : 'Ativar'}
                </button>
              </article>
            ))}
          </div>
        )}
      </section>

      <aside className="webhooks-nota">
        <strong>Sobre a segurança das integrações</strong>
        <p>
          As entregas usam assinatura HMAC-SHA256. O receptor deve validar o cabeçalho
          <code> X-MetaLab-Signature </code> com o segredo cadastrado. Os dados enviados
          não incluem CPF, e-mail, telefone ou nome dos participantes.
        </p>
      </aside>
    </main>
  );
}
